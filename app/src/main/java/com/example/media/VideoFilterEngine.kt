package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.media3.common.Effect
import androidx.media3.common.OverlaySettings
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.StaticOverlaySettings
import com.example.data.model.CustomFontEntry
import com.example.data.model.FontCatalog
import com.example.data.model.SubtitleAlignment
import com.example.data.model.SubtitleCue
import com.example.data.model.SubtitleLanguageMode
import com.example.data.model.SubtitleStyle
import com.example.data.model.VideoProject
import kotlin.math.abs
import kotlin.math.roundToInt

@UnstableApi
object VideoFilterEngine {

    fun buildVideoEffects(
        context: Context,
        project: VideoProject,
        includeSubtitles: Boolean,
        customFonts: List<CustomFontEntry> = emptyList(),
        targetHeight: Int? = null
    ): List<Effect> {
        val effects = mutableListOf<Effect>()

        if (project.isGrayscale) {
            effects.add(RgbFilter.createGrayscaleFilter())
        }
        if (project.isInverted) {
            effects.add(RgbFilter.createInvertedFilter())
        }
        if (abs(project.contrast) > 0.01f) {
            effects.add(Contrast(project.contrast.coerceIn(-0.95f, 0.95f)))
        }
        if (abs(project.saturation) > 0.5f || abs(project.lightness) > 0.5f) {
            effects.add(
                HslAdjustment.Builder()
                    .adjustSaturation(project.saturation.coerceIn(-100f, 100f))
                    .adjustLightness(project.lightness.coerceIn(-100f, 100f))
                    .build()
            )
        }
        if (targetHeight != null) {
            effects.add(Presentation.createForHeight(targetHeight))
        }
        if (includeSubtitles && project.subtitleCues.isNotEmpty()) {
            effects.add(OverlayEffect(listOf(SubtitleBitmapOverlay(context, project, customFonts))))
        }

        return effects
    }

    fun formatSubtitleText(
        cue: SubtitleCue,
        mode: SubtitleLanguageMode
    ): String {
        val ar = cue.arabicText.trim()
        val en = cue.englishText.trim()
        return when (mode) {
            SubtitleLanguageMode.ARABIC_ONLY -> ar.ifEmpty { en }
            SubtitleLanguageMode.ENGLISH_ONLY -> en.ifEmpty { ar }
            SubtitleLanguageMode.BILINGUAL -> listOf(en, ar).filter { it.isNotEmpty() }.joinToString("\n")
        }
    }
}

@UnstableApi
private class SubtitleBitmapOverlay(
    context: Context,
    private val project: VideoProject,
    customFonts: List<CustomFontEntry>
) : BitmapOverlay() {

    private val arabicTypeface: Typeface = FontCatalog.resolveAndroidTypeface(
        context = context,
        fontId = project.subtitleArabicFontId,
        customFonts = customFonts
    )

    private val englishTypeface: Typeface = FontCatalog.resolveAndroidTypeface(
        context = context,
        fontId = project.subtitleEnglishFontId,
        customFonts = customFonts
    )

    private val activeTypeface: Typeface = when (project.subtitleLanguageMode) {
        SubtitleLanguageMode.ENGLISH_ONLY -> englishTypeface
        SubtitleLanguageMode.ARABIC_ONLY, SubtitleLanguageMode.BILINGUAL -> arabicTypeface
    }

    private val emptyBitmap: Bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
    private var cachedCueId: String? = "__init__"
    private var cachedBitmap: Bitmap = emptyBitmap

    private val overlaySettings: StaticOverlaySettings by lazy {
        val ndcY = (1f - 2f * project.subtitleYFraction).coerceIn(-0.9f, 0.9f)
        val (ndcX, anchorX) = when (project.subtitleAlignment) {
            SubtitleAlignment.LEFT -> -0.88f to -1f
            SubtitleAlignment.CENTER -> 0f to 0f
            SubtitleAlignment.RIGHT_RTL -> 0.88f to 1f
        }
        StaticOverlaySettings.Builder()
            .setBackgroundFrameAnchor(ndcX, ndcY)
            .setOverlayFrameAnchor(anchorX, 0f)
            .build()
    }

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings = overlaySettings

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val timelineMs = project.trimStartMs + (presentationTimeUs / 1_000L)
        val activeCue = project.subtitleCues.firstOrNull { cue ->
            timelineMs in cue.startMs..cue.endMs
        }

        if (activeCue == null) {
            cachedCueId = null
            return emptyBitmap
        }

        val text = VideoFilterEngine.formatSubtitleText(activeCue, project.subtitleLanguageMode)
        if (text.isBlank()) {
            cachedCueId = null
            return emptyBitmap
        }

        if (activeCue.id == cachedCueId) {
            return cachedBitmap
        }

        cachedCueId = activeCue.id
        cachedBitmap = renderSubtitleBitmap(text)
        return cachedBitmap
    }

    private fun renderSubtitleBitmap(text: String): Bitmap {
        val maxWidth = 860
        val paddingH = 28f
        val paddingV = 16f
        val textSizePx = (project.subtitleFontSizeSp * 1.9f).coerceIn(28f, 76f)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = textSizePx
            typeface = activeTypeface
        }

        val strokePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = textSizePx
            typeface = activeTypeface
            style = Paint.Style.STROKE
            strokeWidth = 7f
        }

        val alignment = when (project.subtitleAlignment) {
            SubtitleAlignment.LEFT -> Layout.Alignment.ALIGN_NORMAL
            SubtitleAlignment.CENTER -> Layout.Alignment.ALIGN_CENTER
            SubtitleAlignment.RIGHT_RTL -> Layout.Alignment.ALIGN_OPPOSITE
        }

        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, textPaint, maxWidth)
            .setAlignment(alignment)
            .setLineSpacing(4f, 1.08f)
            .setIncludePad(false)
            .build()

        var maxLineWidth = 0f
        for (i in 0 until layout.lineCount) {
            maxLineWidth = maxOf(maxLineWidth, layout.getLineWidth(i))
        }

        val bmpWidth = (maxLineWidth + paddingH * 2f).roundToInt().coerceIn(80, maxWidth + (paddingH * 2).roundToInt())
        val bmpHeight = (layout.height + paddingV * 2f).roundToInt().coerceAtLeast(48)

        val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (project.subtitleStyle) {
            SubtitleStyle.CINEMA_BOX -> {
                bgPaint.color = Color.argb(185, 11, 13, 17)
                canvas.drawRoundRect(
                    RectF(0f, 0f, bmpWidth.toFloat(), bmpHeight.toFloat()),
                    16f,
                    16f,
                    bgPaint
                )
            }
            SubtitleStyle.PILL_BADGE -> {
                bgPaint.color = Color.argb(230, 245, 166, 35)
                textPaint.color = Color.rgb(11, 13, 17)
                canvas.drawRoundRect(
                    RectF(0f, 0f, bmpWidth.toFloat(), bmpHeight.toFloat()),
                    bmpHeight / 2f,
                    bmpHeight / 2f,
                    bgPaint
                )
            }
            SubtitleStyle.BOLD_OUTLINE -> Unit
        }

        canvas.save()
        val dx = when (alignment) {
            Layout.Alignment.ALIGN_CENTER -> (bmpWidth - layout.width) / 2f
            Layout.Alignment.ALIGN_OPPOSITE -> bmpWidth - layout.width - paddingH
            else -> paddingH
        }
        canvas.translate(dx, paddingV)

        if (project.subtitleStyle == SubtitleStyle.BOLD_OUTLINE) {
            val strokeLayout = StaticLayout.Builder
                .obtain(text, 0, text.length, strokePaint, maxWidth)
                .setAlignment(alignment)
                .setLineSpacing(4f, 1.08f)
                .setIncludePad(false)
                .build()
            strokeLayout.draw(canvas)
        }
        layout.draw(canvas)
        canvas.restore()

        return bitmap
    }
}
