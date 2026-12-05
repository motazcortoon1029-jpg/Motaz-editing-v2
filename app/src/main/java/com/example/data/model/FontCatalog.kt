package com.example.data.model

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.FontRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File

enum class FontScript {
    ARABIC,
    ENGLISH
}

data class BundledFontOption(
    val id: String,
    val displayName: String,
    val arabicSample: String,
    val categoryLabel: String,
    val script: FontScript,
    @FontRes val fontRes: Int
)

@Serializable
data class CustomFontEntry(
    val id: String,
    val displayName: String,
    val filePath: String,
    val script: String // "ARABIC" or "ENGLISH"
)

object FontCatalog {

    val arabicFonts: List<BundledFontOption> = listOf(
        BundledFontOption("ar_cairo", "Cairo", "القاهرة الحديث", "Modern Geometric", FontScript.ARABIC, R.font.cairo),
        BundledFontOption("ar_amiri", "Amiri", "الأميري الكلاسيكي", "Classic Naskh", FontScript.ARABIC, R.font.amiri),
        BundledFontOption("ar_tajawal", "Tajawal", "تجول العصري", "Clean UI Sans", FontScript.ARABIC, R.font.tajawal),
        BundledFontOption("ar_almarai", "Almarai", "المراعي الواضح", "Broadcast Bold", FontScript.ARABIC, R.font.almarai),
        BundledFontOption("ar_changa", "Changa", "تشانغا الهندسي", "Geometric Display", FontScript.ARABIC, R.font.changa),
        BundledFontOption("ar_noto_kufi", "Noto Kufi Arabic", "كوفي نوتو", "Traditional Kufi", FontScript.ARABIC, R.font.noto_kufi_arabic),
        BundledFontOption("ar_noto_naskh", "Noto Naskh Arabic", "نسخ نوتو", "Editorial Naskh", FontScript.ARABIC, R.font.noto_naskh_arabic),
        BundledFontOption("ar_reem_kufi", "Reem Kufi", "ريم كوفي", "Artistic Kufi", FontScript.ARABIC, R.font.reem_kufi),
        BundledFontOption("ar_aref_ruqaa", "Aref Ruqaa", "عارف رقعة", "Ruq'ah Calligraphy", FontScript.ARABIC, R.font.aref_ruqaa),
        BundledFontOption("ar_rakkas", "Rakkas", "رقّاص الفني", "Poster Ruq'ah", FontScript.ARABIC, R.font.rakkas),
        BundledFontOption("ar_lalezar", "Lalezar", "لاله زار العريض", "Bold Poster", FontScript.ARABIC, R.font.lalezar)
    )

    val englishFonts: List<BundledFontOption> = listOf(
        BundledFontOption("en_cinzel", "Cinzel", "CINZEL SERIF", "Roman Logo Serif", FontScript.ENGLISH, R.font.cinzel),
        BundledFontOption("en_playfair", "Playfair Display", "Playfair Editorial", "Luxury Serif", FontScript.ENGLISH, R.font.playfair_display),
        BundledFontOption("en_space_grotesk", "Space Grotesk", "Space Grotesk", "Studio Display", FontScript.ENGLISH, R.font.space_grotesk),
        BundledFontOption("en_plus_jakarta", "Plus Jakarta Sans", "Plus Jakarta", "Modern Sans", FontScript.ENGLISH, R.font.plus_jakarta_sans),
        BundledFontOption("en_montserrat", "Montserrat", "MONTSERRAT", "Geometric Reels", FontScript.ENGLISH, R.font.montserrat),
        BundledFontOption("en_bebas", "Bebas Neue", "BEBAS NEUE", "Cinema Condensed", FontScript.ENGLISH, R.font.bebas_neue),
        BundledFontOption("en_oswald", "Oswald", "OSWALD BOLD", "Headline Condensed", FontScript.ENGLISH, R.font.oswald),
        BundledFontOption("en_anton", "Anton", "ANTON IMPACT", "Heavy Social", FontScript.ENGLISH, R.font.anton),
        BundledFontOption("en_merriweather", "Merriweather", "Merriweather", "Classic Book Serif", FontScript.ENGLISH, R.font.merriweather),
        BundledFontOption("en_pacifico", "Pacifico", "Pacifico Script", "Brush Script", FontScript.ENGLISH, R.font.pacifico),
        BundledFontOption("en_jetbrains", "JetBrains Mono", "MONO 00:12", "Timecode Mono", FontScript.ENGLISH, R.font.jetbrains_mono)
    )

    val allBundledFonts: List<BundledFontOption> = arabicFonts + englishFonts

    fun findBundled(fontId: String): BundledFontOption? =
        allBundledFonts.firstOrNull { it.id == fontId }

    fun resolveComposeFontFamily(
        fontId: String,
        customFonts: List<CustomFontEntry>,
        fallback: FontFamily
    ): FontFamily {
        findBundled(fontId)?.let { option ->
            return FontFamily(
                Font(option.fontRes, FontWeight.Normal),
                Font(option.fontRes, FontWeight.Medium),
                Font(option.fontRes, FontWeight.SemiBold),
                Font(option.fontRes, FontWeight.Bold)
            )
        }
        customFonts.firstOrNull { it.id == fontId }?.let { custom ->
            val file = File(custom.filePath)
            if (file.exists()) {
                val tf = runCatching { Typeface.createFromFile(file) }.getOrNull()
                if (tf != null) {
                    return FontFamily(tf)
                }
            }
        }
        return fallback
    }

    fun resolveAndroidTypeface(
        context: Context,
        fontId: String,
        customFonts: List<CustomFontEntry>
    ): Typeface {
        findBundled(fontId)?.let { option ->
            return ResourcesCompat.getFont(context, option.fontRes) ?: Typeface.DEFAULT_BOLD
        }
        customFonts.firstOrNull { it.id == fontId }?.let { custom ->
            val file = File(custom.filePath)
            if (file.exists()) {
                runCatching { Typeface.createFromFile(file) }.getOrNull()?.let { return it }
            }
        }
        return ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
    }

    suspend fun importCustomFont(
        context: Context,
        uri: Uri,
        script: FontScript
    ): Result<CustomFontEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = queryDisplayName(context, uri) ?: "CustomFont_${System.currentTimeMillis()}.ttf"
            val ext = fileName.substringAfterLast('.', "ttf").lowercase()
            require(ext == "ttf" || ext == "otf") {
                "Please select a .ttf or .otf font file."
            }
            val dir = File(context.filesDir, "custom_fonts").apply { mkdirs() }
            val dest = File(dir, "font_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Unable to read selected font file.")

            // Validate the typeface actually loads cleanly on Android
            val validated = runCatching { Typeface.createFromFile(dest) }.getOrNull()
            if (validated == null) {
                dest.delete()
                error("Invalid or corrupted font file.")
            }

            CustomFontEntry(
                id = "custom_${System.currentTimeMillis()}",
                displayName = fileName.substringBeforeLast('.'),
                filePath = dest.absolutePath,
                script = script.name
            )
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
