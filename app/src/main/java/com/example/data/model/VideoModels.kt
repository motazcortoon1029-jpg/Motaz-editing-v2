package com.example.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

enum class FilterPreset(
    val label: String,
    val subtitle: String,
    val contrast: Float,
    val saturation: Float,
    val lightness: Float,
    val grayscale: Boolean,
    val inverted: Boolean
) {
    ORIGINAL(
        label = "Original",
        subtitle = "Unaltered source",
        contrast = 0f,
        saturation = 0f,
        lightness = 0f,
        grayscale = false,
        inverted = false
    ),
    STARK_MONO(
        label = "Stark Mono",
        subtitle = "High-contrast noir B&W",
        contrast = 0.72f,
        saturation = -100f,
        lightness = -8f,
        grayscale = true,
        inverted = false
    ),
    CRISP_HD(
        label = "Crisp HD",
        subtitle = "Sharp clarity & punch",
        contrast = 0.24f,
        saturation = 18f,
        lightness = 4f,
        grayscale = false,
        inverted = false
    ),
    CINEMA_NOIR(
        label = "Cinema Noir",
        subtitle = "Smooth silver screen",
        contrast = 0.42f,
        saturation = -100f,
        lightness = 2f,
        grayscale = true,
        inverted = false
    ),
    VIBRANT_SOCIAL(
        label = "Vibrant",
        subtitle = "Rich reels color pop",
        contrast = 0.16f,
        saturation = 36f,
        lightness = 6f,
        grayscale = false,
        inverted = false
    ),
    RETRO_INVERTED(
        label = "X-Ray",
        subtitle = "Negative horror look",
        contrast = 0.28f,
        saturation = 0f,
        lightness = 0f,
        grayscale = false,
        inverted = true
    )
}

enum class SubtitlePositionPreset(val label: String, val yFraction: Float) {
    TOP("Top", 0.12f),
    UPPER_MID("Upper", 0.28f),
    CENTER("Center", 0.50f),
    LOWER_MID("Lower", 0.70f),
    BOTTOM("Bottom", 0.86f)
}

enum class SubtitleAlignment(val label: String) {
    RIGHT_RTL("Right (RTL)"),
    CENTER("Center"),
    LEFT("Left")
}

enum class SubtitleStyle(val label: String) {
    CINEMA_BOX("Cinema Box"),
    BOLD_OUTLINE("Crisp Outline"),
    PILL_BADGE("Pill Tag")
}

enum class SubtitleLanguageMode(val label: String) {
    ARABIC_ONLY("Arabic"),
    BILINGUAL("EN + AR"),
    ENGLISH_ONLY("English")
}

@Serializable
data class SubtitleCue(
    val id: String = UUID.randomUUID().toString(),
    val startMs: Long,
    val endMs: Long,
    val englishText: String,
    val arabicText: String = ""
)

enum class ExportResolution(val label: String, val targetHeight: Int?) {
    HD_720P("720p HD", 720),
    FHD_1080P("1080p Full HD", 1080),
    SOURCE_ORIGINAL("Original Quality", null)
}

enum class ExportCodec(val label: String, val description: String) {
    H264("H.264 (MP4)", "Best social media compatibility"),
    HEVC("H.265 / HEVC", "Ultra-sharp, compact file size")
}

data class VideoProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val sourceVideoUri: String,
    val durationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = durationMs,
    val filterPreset: FilterPreset = FilterPreset.ORIGINAL,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val lightness: Float = 0f,
    val isGrayscale: Boolean = false,
    val isInverted: Boolean = false,
    val removeOriginalAudio: Boolean = false,
    val backgroundAudioUri: String? = null,
    val backgroundAudioTitle: String? = null,
    val loopBackgroundAudio: Boolean = true,
    val voiceoverPath: String? = null,
    val subtitleCues: List<SubtitleCue> = emptyList(),
    val subtitleYFraction: Float = SubtitlePositionPreset.BOTTOM.yFraction,
    val subtitleAlignment: SubtitleAlignment = SubtitleAlignment.CENTER,
    val subtitleStyle: SubtitleStyle = SubtitleStyle.CINEMA_BOX,
    val subtitleLanguageMode: SubtitleLanguageMode = SubtitleLanguageMode.ARABIC_ONLY,
    val subtitleFontSizeSp: Float = 22f,
    val subtitleArabicFontId: String = "ar_cairo",
    val subtitleEnglishFontId: String = "en_cinzel",
    val lastExportedPath: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
)
