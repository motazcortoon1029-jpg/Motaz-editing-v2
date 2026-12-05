package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.FilterPreset
import com.example.data.model.SubtitleAlignment
import com.example.data.model.SubtitleCue
import com.example.data.model.SubtitleLanguageMode
import com.example.data.model.SubtitleStyle
import com.example.data.model.VideoProject
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "video_projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceVideoUri: String,
    val durationMs: Long,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val filterPresetName: String,
    val contrast: Float,
    val saturation: Float,
    val lightness: Float,
    val isGrayscale: Boolean,
    val isInverted: Boolean,
    val removeOriginalAudio: Boolean,
    val backgroundAudioUri: String?,
    val backgroundAudioTitle: String?,
    val loopBackgroundAudio: Boolean,
    val voiceoverPath: String?,
    val subtitleCuesJson: String,
    val subtitleYFraction: Float,
    val subtitleAlignmentName: String,
    val subtitleStyleName: String,
    val subtitleLanguageModeName: String,
    val subtitleFontSizeSp: Float,
    val subtitleArabicFontId: String = "ar_cairo",
    val subtitleEnglishFontId: String = "en_cinzel",
    val lastExportedPath: String?,
    val updatedAtMs: Long
) {
    fun toDomain(json: Json): VideoProject {
        val cues = runCatching {
            json.decodeFromString<List<SubtitleCue>>(subtitleCuesJson)
        }.getOrDefault(emptyList())

        return VideoProject(
            id = id,
            title = title,
            sourceVideoUri = sourceVideoUri,
            durationMs = durationMs,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs,
            filterPreset = FilterPreset.entries.firstOrNull { it.name == filterPresetName }
                ?: FilterPreset.ORIGINAL,
            contrast = contrast,
            saturation = saturation,
            lightness = lightness,
            isGrayscale = isGrayscale,
            isInverted = isInverted,
            removeOriginalAudio = removeOriginalAudio,
            backgroundAudioUri = backgroundAudioUri,
            backgroundAudioTitle = backgroundAudioTitle,
            loopBackgroundAudio = loopBackgroundAudio,
            voiceoverPath = voiceoverPath,
            subtitleCues = cues,
            subtitleYFraction = subtitleYFraction,
            subtitleAlignment = SubtitleAlignment.entries.firstOrNull { it.name == subtitleAlignmentName }
                ?: SubtitleAlignment.CENTER,
            subtitleStyle = SubtitleStyle.entries.firstOrNull { it.name == subtitleStyleName }
                ?: SubtitleStyle.CINEMA_BOX,
            subtitleLanguageMode = SubtitleLanguageMode.entries.firstOrNull { it.name == subtitleLanguageModeName }
                ?: SubtitleLanguageMode.ARABIC_ONLY,
            subtitleFontSizeSp = subtitleFontSizeSp,
            subtitleArabicFontId = subtitleArabicFontId,
            subtitleEnglishFontId = subtitleEnglishFontId,
            lastExportedPath = lastExportedPath,
            updatedAtMs = updatedAtMs
        )
    }

    companion object {
        fun fromDomain(project: VideoProject, json: Json): ProjectEntity {
            return ProjectEntity(
                id = project.id,
                title = project.title,
                sourceVideoUri = project.sourceVideoUri,
                durationMs = project.durationMs,
                trimStartMs = project.trimStartMs,
                trimEndMs = project.trimEndMs,
                filterPresetName = project.filterPreset.name,
                contrast = project.contrast,
                saturation = project.saturation,
                lightness = project.lightness,
                isGrayscale = project.isGrayscale,
                isInverted = project.isInverted,
                removeOriginalAudio = project.removeOriginalAudio,
                backgroundAudioUri = project.backgroundAudioUri,
                backgroundAudioTitle = project.backgroundAudioTitle,
                loopBackgroundAudio = project.loopBackgroundAudio,
                voiceoverPath = project.voiceoverPath,
                subtitleCuesJson = json.encodeToString(project.subtitleCues),
                subtitleYFraction = project.subtitleYFraction,
                subtitleAlignmentName = project.subtitleAlignment.name,
                subtitleStyleName = project.subtitleStyle.name,
                subtitleLanguageModeName = project.subtitleLanguageMode.name,
                subtitleFontSizeSp = project.subtitleFontSizeSp,
                subtitleArabicFontId = project.subtitleArabicFontId,
                subtitleEnglishFontId = project.subtitleEnglishFontId,
                lastExportedPath = project.lastExportedPath,
                updatedAtMs = project.updatedAtMs
            )
        }
    }
}
