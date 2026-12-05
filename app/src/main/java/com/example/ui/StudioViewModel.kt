package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.example.data.ai.PlaceholderTranslationRepository
import com.example.data.ai.TranslationRepository
import com.example.data.local.AppLanguage
import com.example.data.local.AppPreferences
import com.example.data.local.MotazDatabase
import com.example.data.local.ProjectRepository
import com.example.data.local.StudioSettings
import com.example.data.model.ExportCodec
import com.example.data.model.ExportResolution
import com.example.data.model.FilterPreset
import com.example.data.model.FontCatalog
import com.example.data.model.FontScript
import com.example.data.model.SubtitleAlignment
import com.example.data.model.SubtitleCue
import com.example.data.model.SubtitleLanguageMode
import com.example.data.model.SubtitlePositionPreset
import com.example.data.model.SubtitleStyle
import com.example.data.model.VideoProject
import com.example.media.ExportState
import com.example.media.MediaAssetHelper
import com.example.media.VideoExportManager
import com.example.media.VoiceoverRecorder
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class EditorToolTab(val label: String) {
    TRIM("Trim"),
    FILTERS("Filters"),
    AUDIO("Audio"),
    SUBTITLES("Subtitles")
}

sealed interface TranslationUiState {
    data object Idle : TranslationUiState
    data object Translating : TranslationUiState
    data class Completed(val isPlaceholder: Boolean, val translatedCount: Int) : TranslationUiState
    data class Error(val message: String) : TranslationUiState
}

@UnstableApi
class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MotazDatabase.getInstance(application)
    private val projectRepository = ProjectRepository(database.projectDao())
    private val appPreferences = AppPreferences(application)
    private val translationRepository: TranslationRepository = PlaceholderTranslationRepository()
    private val exportManager = VideoExportManager(application)
    val voiceoverRecorder = VoiceoverRecorder(application)

    val studioSettings: StateFlow<StudioSettings> = appPreferences.settings

    val projects: StateFlow<List<VideoProject>> = projectRepository.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeProject = MutableStateFlow<VideoProject?>(null)
    val activeProject: StateFlow<VideoProject?> = _activeProject.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _selectedTab = MutableStateFlow(EditorToolTab.FILTERS)
    val selectedTab: StateFlow<EditorToolTab> = _selectedTab.asStateFlow()

    private val _translationState = MutableStateFlow<TranslationUiState>(TranslationUiState.Idle)
    val translationState: StateFlow<TranslationUiState> = _translationState.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val isPlaceholderTranslation: Boolean
        get() = translationRepository.isPlaceholderBackend

    private var saveJob: Job? = null

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectTab(tab: EditorToolTab) {
        _selectedTab.value = tab
    }

    fun importVideo(uri: Uri, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            _isImporting.value = true
            val result = MediaAssetHelper.importPickedMedia(
                context = getApplication(),
                sourceUri = uri,
                subdir = "videos",
                defaultName = "Motaz Clip"
            )
            _isImporting.value = false
            result.onSuccess { info ->
                val project = VideoProject(
                    title = info.displayName,
                    sourceVideoUri = info.uriString,
                    durationMs = info.durationMs,
                    trimStartMs = 0L,
                    trimEndMs = info.durationMs
                )
                projectRepository.saveProject(project)
                _activeProject.value = project
                _exportState.value = ExportState.Idle
                _translationState.value = TranslationUiState.Idle
                onCreated(project.id)
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to import selected video."
            }
        }
    }

    fun loadProject(projectId: String) {
        viewModelScope.launch {
            if (_activeProject.value?.id == projectId) return@launch
            val loaded = projectRepository.getProject(projectId)
            _activeProject.value = loaded
            _exportState.value = ExportState.Idle
            _translationState.value = TranslationUiState.Idle
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
            if (_activeProject.value?.id == projectId) {
                _activeProject.value = null
            }
        }
    }

    fun renameProject(projectId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val currentActive = _activeProject.value
            val target = if (currentActive?.id == projectId) {
                currentActive
            } else {
                projectRepository.getProject(projectId)
            } ?: return@launch

            val updated = target.copy(title = trimmed)
            if (currentActive?.id == projectId) {
                _activeProject.value = updated
            }
            projectRepository.saveProject(updated)
        }
    }

    fun duplicateProject(projectId: String, copySuffix: String = "Copy") {
        viewModelScope.launch {
            val source = projectRepository.getProject(projectId) ?: return@launch
            val duplicate = source.copy(
                id = UUID.randomUUID().toString(),
                title = "${source.title} ($copySuffix)",
                lastExportedPath = null,
                updatedAtMs = System.currentTimeMillis()
            )
            projectRepository.saveProject(duplicate)
        }
    }

    private fun updateProject(transform: (VideoProject) -> VideoProject) {
        val current = _activeProject.value ?: return
        val updated = transform(current)
        _activeProject.value = updated
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250)
            projectRepository.saveProject(updated)
        }
    }

    fun updateTitle(newTitle: String) {
        updateProject { it.copy(title = newTitle) }
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        updateProject { project ->
            val safeStart = startMs.coerceIn(0L, (project.durationMs - 500L).coerceAtLeast(0L))
            val safeEnd = endMs.coerceIn((safeStart + 500L).coerceAtMost(project.durationMs), project.durationMs)
            project.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
        }
    }

    fun applyFilterPreset(preset: FilterPreset) {
        updateProject {
            it.copy(
                filterPreset = preset,
                contrast = preset.contrast,
                saturation = preset.saturation,
                lightness = preset.lightness,
                isGrayscale = preset.grayscale,
                isInverted = preset.inverted
            )
        }
    }

    fun updateContrast(value: Float) {
        updateProject { it.copy(contrast = value.coerceIn(-0.95f, 0.95f)) }
    }

    fun updateSaturation(value: Float) {
        updateProject { it.copy(saturation = value.coerceIn(-100f, 100f)) }
    }

    fun updateLightness(value: Float) {
        updateProject { it.copy(lightness = value.coerceIn(-60f, 60f)) }
    }

    fun toggleGrayscale(enabled: Boolean) {
        updateProject { it.copy(isGrayscale = enabled) }
    }

    fun toggleInverted(enabled: Boolean) {
        updateProject { it.copy(isInverted = enabled) }
    }

    fun toggleRemoveOriginalAudio(remove: Boolean) {
        updateProject { it.copy(removeOriginalAudio = remove) }
    }

    fun importBackgroundAudio(uri: Uri) {
        viewModelScope.launch {
            val result = MediaAssetHelper.importPickedMedia(
                context = getApplication(),
                sourceUri = uri,
                subdir = "audio",
                defaultName = "Background Track"
            )
            result.onSuccess { info ->
                updateProject {
                    it.copy(
                        backgroundAudioUri = info.uriString,
                        backgroundAudioTitle = info.displayName
                    )
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not load audio file."
            }
        }
    }

    fun removeBackgroundAudio() {
        updateProject {
            it.copy(backgroundAudioUri = null, backgroundAudioTitle = null)
        }
    }

    fun toggleLoopBackgroundAudio(loop: Boolean) {
        updateProject { it.copy(loopBackgroundAudio = loop) }
    }

    fun startVoiceoverRecording() {
        val projectId = _activeProject.value?.id ?: return
        voiceoverRecorder.startRecording(projectId, viewModelScope).onFailure { err ->
            _statusMessage.value = err.localizedMessage ?: "Failed to start microphone recording."
        }
    }

    fun stopVoiceoverRecording() {
        val path = voiceoverRecorder.stopRecording() ?: return
        updateProject { it.copy(voiceoverPath = path) }
    }

    fun removeVoiceover() {
        updateProject { it.copy(voiceoverPath = null) }
    }

    fun addSubtitleCue(startMs: Long, endMs: Long, englishText: String, arabicText: String = "") {
        val project = _activeProject.value ?: return
        val safeStart = startMs.coerceIn(0L, (project.durationMs - 400L).coerceAtLeast(0L))
        val safeEnd = endMs.coerceIn((safeStart + 400L).coerceAtMost(project.durationMs), project.durationMs)
        val cue = SubtitleCue(
            startMs = safeStart,
            endMs = safeEnd,
            englishText = englishText.trim(),
            arabicText = arabicText.trim()
        )
        updateProject { p ->
            p.copy(subtitleCues = (p.subtitleCues + cue).sortedBy { it.startMs })
        }
    }

    fun updateSubtitleCue(cueId: String, startMs: Long, endMs: Long, englishText: String, arabicText: String) {
        val project = _activeProject.value ?: return
        val safeStart = startMs.coerceIn(0L, (project.durationMs - 400L).coerceAtLeast(0L))
        val safeEnd = endMs.coerceIn((safeStart + 400L).coerceAtMost(project.durationMs), project.durationMs)
        updateProject { p ->
            p.copy(
                subtitleCues = p.subtitleCues.map { cue ->
                    if (cue.id == cueId) {
                        cue.copy(
                            startMs = safeStart,
                            endMs = safeEnd,
                            englishText = englishText.trim(),
                            arabicText = arabicText.trim()
                        )
                    } else cue
                }.sortedBy { it.startMs }
            )
        }
    }

    fun deleteSubtitleCue(cueId: String) {
        updateProject { p ->
            p.copy(subtitleCues = p.subtitleCues.filterNot { it.id == cueId })
        }
    }

    fun selectSubtitlePositionPreset(preset: SubtitlePositionPreset) {
        updateProject { it.copy(subtitleYFraction = preset.yFraction) }
    }

    fun updateSubtitleYFraction(fraction: Float) {
        updateProject { it.copy(subtitleYFraction = fraction.coerceIn(0.08f, 0.92f)) }
    }

    fun updateSubtitleAlignment(alignment: SubtitleAlignment) {
        updateProject { it.copy(subtitleAlignment = alignment) }
    }

    fun updateSubtitleStyle(style: SubtitleStyle) {
        updateProject { it.copy(subtitleStyle = style) }
    }

    fun updateSubtitleLanguageMode(mode: SubtitleLanguageMode) {
        updateProject { it.copy(subtitleLanguageMode = mode) }
    }

    fun updateSubtitleFontSize(sizeSp: Float) {
        updateProject { it.copy(subtitleFontSizeSp = sizeSp.coerceIn(14f, 34f)) }
    }

    fun updateSubtitleArabicFont(fontId: String) {
        updateProject { it.copy(subtitleArabicFontId = fontId) }
    }

    fun updateSubtitleEnglishFont(fontId: String) {
        updateProject { it.copy(subtitleEnglishFontId = fontId) }
    }

    fun setAppLanguage(language: AppLanguage) {
        appPreferences.setLanguage(language)
    }

    fun setAppArabicFont(fontId: String) {
        appPreferences.setAppArabicFont(fontId)
    }

    fun setAppEnglishFont(fontId: String) {
        appPreferences.setAppEnglishFont(fontId)
    }

    fun importCustomFont(uri: Uri, script: FontScript, applyToActiveProject: Boolean = false) {
        viewModelScope.launch {
            FontCatalog.importCustomFont(getApplication(), uri, script).onSuccess { entry ->
                appPreferences.addCustomFont(entry)
                if (script == FontScript.ARABIC) {
                    appPreferences.setAppArabicFont(entry.id)
                    if (applyToActiveProject) updateSubtitleArabicFont(entry.id)
                } else {
                    appPreferences.setAppEnglishFont(entry.id)
                    if (applyToActiveProject) updateSubtitleEnglishFont(entry.id)
                }
                _statusMessage.value = "Imported font: ${entry.displayName}"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to import font file."
            }
        }
    }

    fun deleteCustomFont(fontId: String) {
        appPreferences.deleteCustomFont(fontId)
    }

    fun translateAllSubtitlesToArabic() {
        val project = _activeProject.value ?: return
        val cuesToTranslate = project.subtitleCues.filter { it.englishText.isNotBlank() }
        if (cuesToTranslate.isEmpty()) {
            _translationState.value = TranslationUiState.Error("Add at least one English subtitle line first.")
            return
        }
        viewModelScope.launch {
            _translationState.value = TranslationUiState.Translating
            val result = translationRepository.translateEnglishToArabic(cuesToTranslate.map { it.englishText })
            result.onSuccess { arabicLines ->
                val mapById = cuesToTranslate.mapIndexed { idx, cue ->
                    cue.id to (arabicLines.getOrNull(idx) ?: "")
                }.toMap()
                updateProject { p ->
                    p.copy(
                        subtitleCues = p.subtitleCues.map { cue ->
                            val translated = mapById[cue.id]
                            if (translated != null) cue.copy(arabicText = translated) else cue
                        }
                    )
                }
                _translationState.value = TranslationUiState.Completed(
                    isPlaceholder = translationRepository.isPlaceholderBackend,
                    translatedCount = cuesToTranslate.size
                )
            }.onFailure { err ->
                _translationState.value = TranslationUiState.Error(
                    err.localizedMessage ?: "Translation failed."
                )
            }
        }
    }

    fun startExport(resolution: ExportResolution, codec: ExportCodec) {
        val project = _activeProject.value ?: return
        exportManager.startExport(
            project = project,
            resolution = resolution,
            codec = codec,
            customFonts = studioSettings.value.customFonts
        ) { state ->
            _exportState.value = state
            if (state is ExportState.Completed) {
                updateProject { it.copy(lastExportedPath = state.filePath) }
            }
        }
    }

    fun cancelExport() {
        exportManager.cancelExport()
        _exportState.value = ExportState.Idle
    }

    fun resetExportState() {
        _exportState.value = ExportState.Idle
    }

    fun saveExportToGallery() {
        val completed = _exportState.value as? ExportState.Completed ?: return
        val title = _activeProject.value?.title ?: "MotazEdit"
        viewModelScope.launch {
            val result = exportManager.saveToGallery(completed.filePath, "${title}_motaz")
            result.onSuccess { galleryUri ->
                _exportState.value = completed.copy(savedToGalleryUri = galleryUri)
                _statusMessage.value = "Saved high-quality MP4 to Movies/MotazEditing."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save video to Gallery."
            }
        }
    }

    fun buildShareIntent(targetPackage: String? = null): Intent? {
        val filePath = (_exportState.value as? ExportState.Completed)?.filePath
            ?: _activeProject.value?.lastExportedPath
            ?: return null
        return exportManager.buildShareIntent(filePath, targetPackage)
    }

    override fun onCleared() {
        super.onCleared()
        exportManager.cancelExport()
        voiceoverRecorder.release()
    }
}
