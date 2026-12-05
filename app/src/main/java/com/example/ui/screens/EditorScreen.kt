package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.example.ui.EditorToolTab
import com.example.ui.StudioViewModel
import com.example.ui.components.AudioPanel
import com.example.ui.components.ExportShareSheet
import com.example.ui.components.FiltersPanel
import com.example.ui.components.SubtitlesPanel
import com.example.ui.components.TrimPanel
import com.example.ui.components.VideoPreviewStage
import com.example.ui.i18n.LocalAppStrings

@UnstableApi
@Composable
fun EditorScreen(
    projectId: String,
    viewModel: StudioViewModel,
    onNavigateBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isRecording by viewModel.voiceoverRecorder.isRecording.collectAsStateWithLifecycle()
    val recAmplitude by viewModel.voiceoverRecorder.amplitudeNormalized.collectAsStateWithLifecycle()
    val recDurationMs by viewModel.voiceoverRecorder.recordingDurationMs.collectAsStateWithLifecycle()

    var showExportSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(projectId) {
        viewModel.loadProject(projectId)
    }

    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMessage!!)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            EditorBottomToolBar(
                selectedTab = selectedTab,
                onSelectTab = viewModel::selectTab
            )
        }
    ) { innerPadding ->
        val activeProject = project
        if (activeProject == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Studio Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("editor_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.backContentDesc
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeProject.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activeProject.filterPreset.label} • ${activeProject.subtitleCues.size} ${strings.subsSuffix}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("editor_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings.settingsLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = {
                                viewModel.resetExportState()
                                showExportSheet = true
                            },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("open_export_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.exportAction,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Live Media3 Video Preview & Transport
                VideoPreviewStage(project = activeProject)

                // Active Editing Tool Panel
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp)
                ) {
                    when (selectedTab) {
                        EditorToolTab.TRIM -> TrimPanel(
                            project = activeProject,
                            onTrimChanged = viewModel::updateTrimRange
                        )

                        EditorToolTab.FILTERS -> FiltersPanel(
                            project = activeProject,
                            onSelectPreset = viewModel::applyFilterPreset,
                            onContrastChange = viewModel::updateContrast,
                            onSaturationChange = viewModel::updateSaturation,
                            onLightnessChange = viewModel::updateLightness,
                            onToggleGrayscale = viewModel::toggleGrayscale,
                            onToggleInverted = viewModel::toggleInverted
                        )

                        EditorToolTab.AUDIO -> AudioPanel(
                            project = activeProject,
                            isRecordingVoiceover = isRecording,
                            recordingAmplitude = recAmplitude,
                            recordingDurationMs = recDurationMs,
                            onToggleRemoveOriginal = viewModel::toggleRemoveOriginalAudio,
                            onImportBackgroundAudio = viewModel::importBackgroundAudio,
                            onRemoveBackgroundAudio = viewModel::removeBackgroundAudio,
                            onToggleLoopBackgroundAudio = viewModel::toggleLoopBackgroundAudio,
                            onStartVoiceover = viewModel::startVoiceoverRecording,
                            onStopVoiceover = viewModel::stopVoiceoverRecording,
                            onDeleteVoiceover = viewModel::removeVoiceover
                        )

                        EditorToolTab.SUBTITLES -> SubtitlesPanel(
                            project = activeProject,
                            isPlaceholderTranslation = viewModel.isPlaceholderTranslation,
                            translationState = translationState,
                            onSelectPositionPreset = viewModel::selectSubtitlePositionPreset,
                            onYFractionChange = viewModel::updateSubtitleYFraction,
                            onSelectAlignment = viewModel::updateSubtitleAlignment,
                            onSelectStyle = viewModel::updateSubtitleStyle,
                            onSelectLanguageMode = viewModel::updateSubtitleLanguageMode,
                            onFontSizeChange = viewModel::updateSubtitleFontSize,
                            onSelectArabicFont = viewModel::updateSubtitleArabicFont,
                            onSelectEnglishFont = viewModel::updateSubtitleEnglishFont,
                            onImportCustomFont = { uri, script ->
                                viewModel.importCustomFont(uri, script, applyToActiveProject = true)
                            },
                            onAddCue = viewModel::addSubtitleCue,
                            onUpdateCue = viewModel::updateSubtitleCue,
                            onDeleteCue = viewModel::deleteSubtitleCue,
                            onTranslateAll = viewModel::translateAllSubtitlesToArabic
                        )
                    }
                }
            }
        }
    }

    if (showExportSheet) {
        ExportShareSheet(
            exportState = exportState,
            onDismiss = { showExportSheet = false },
            onStartExport = viewModel::startExport,
            onCancelExport = viewModel::cancelExport,
            onSaveToGallery = viewModel::saveExportToGallery,
            onShare = { pkg ->
                val shareIntent = viewModel.buildShareIntent(pkg)
                if (shareIntent != null) {
                    context.startActivity(
                        if (pkg == null) shareIntent
                        else Intent.createChooser(shareIntent, strings.shareVideo)
                            .takeIf { shareIntent.resolveActivity(context.packageManager) == null }
                            ?: shareIntent
                    )
                }
            }
        )
    }
}

@Composable
private fun EditorBottomToolBar(
    selectedTab: EditorToolTab,
    onSelectTab: (EditorToolTab) -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            EditorTabButton(
                label = strings.tabTrim,
                tag = EditorToolTab.TRIM.name,
                icon = Icons.Rounded.ContentCut,
                selected = selectedTab == EditorToolTab.TRIM,
                onClick = { onSelectTab(EditorToolTab.TRIM) }
            )
            EditorTabButton(
                label = strings.tabFilters,
                tag = EditorToolTab.FILTERS.name,
                icon = Icons.Rounded.AutoFixHigh,
                selected = selectedTab == EditorToolTab.FILTERS,
                onClick = { onSelectTab(EditorToolTab.FILTERS) }
            )
            EditorTabButton(
                label = strings.tabAudio,
                tag = EditorToolTab.AUDIO.name,
                icon = Icons.Rounded.GraphicEq,
                selected = selectedTab == EditorToolTab.AUDIO,
                onClick = { onSelectTab(EditorToolTab.AUDIO) }
            )
            EditorTabButton(
                label = strings.tabSubtitles,
                tag = EditorToolTab.SUBTITLES.name,
                icon = Icons.Rounded.Subtitles,
                selected = selectedTab == EditorToolTab.SUBTITLES,
                onClick = { onSelectTab(EditorToolTab.SUBTITLES) }
            )
        }
    }
}

@Composable
private fun EditorTabButton(
    label: String,
    tag: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("editor_tab_$tag"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
