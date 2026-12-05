package com.example.data.local

import android.content.Context
import com.example.data.model.CustomFontEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class AppLanguage(val code: String, val nativeLabel: String) {
    ENGLISH("en", "English"),
    ARABIC("ar", "العربية")
}

data class StudioSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val appArabicFontId: String = "ar_cairo",
    val appEnglishFontId: String = "en_plus_jakarta",
    val customFonts: List<CustomFontEntry> = emptyList()
)

class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("motaz_studio_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    private val _settings = MutableStateFlow(loadInitial())
    val settings: StateFlow<StudioSettings> = _settings.asStateFlow()

    private fun loadInitial(): StudioSettings {
        val langName = prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.name)
        val lang = AppLanguage.entries.firstOrNull { it.name == langName } ?: AppLanguage.ENGLISH
        val arFont = prefs.getString(KEY_AR_FONT, "ar_cairo") ?: "ar_cairo"
        val enFont = prefs.getString(KEY_EN_FONT, "en_plus_jakarta") ?: "en_plus_jakarta"
        val customJson = prefs.getString(KEY_CUSTOM_FONTS, "[]") ?: "[]"
        val custom = runCatching { json.decodeFromString<List<CustomFontEntry>>(customJson) }
            .getOrDefault(emptyList())
        return StudioSettings(
            language = lang,
            appArabicFontId = arFont,
            appEnglishFontId = enFont,
            customFonts = custom
        )
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
        _settings.value = _settings.value.copy(language = language)
    }

    fun setAppArabicFont(fontId: String) {
        prefs.edit().putString(KEY_AR_FONT, fontId).apply()
        _settings.value = _settings.value.copy(appArabicFontId = fontId)
    }

    fun setAppEnglishFont(fontId: String) {
        prefs.edit().putString(KEY_EN_FONT, fontId).apply()
        _settings.value = _settings.value.copy(appEnglishFontId = fontId)
    }

    fun addCustomFont(entry: CustomFontEntry) {
        val updated = _settings.value.customFonts + entry
        prefs.edit().putString(KEY_CUSTOM_FONTS, json.encodeToString(updated)).apply()
        _settings.value = _settings.value.copy(customFonts = updated)
    }

    fun deleteCustomFont(fontId: String) {
        val updated = _settings.value.customFonts.filterNot { it.id == fontId }
        prefs.edit().putString(KEY_CUSTOM_FONTS, json.encodeToString(updated)).apply()
        _settings.value = _settings.value.copy(customFonts = updated)
    }

    companion object {
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_AR_FONT = "app_arabic_font"
        private const val KEY_EN_FONT = "app_english_font"
        private const val KEY_CUSTOM_FONTS = "custom_fonts_json"
    }
}
