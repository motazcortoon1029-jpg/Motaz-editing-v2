package com.example.data.ai

import kotlinx.coroutines.delay

/**
 * Single AI translation interface so live Gemini via Firebase AI Logic can be plugged in
 * seamlessly once Firebase is enabled, while clearly surfacing sample output when Firebase is disabled.
 */
interface TranslationRepository {
    val isPlaceholderBackend: Boolean
    suspend fun translateEnglishToArabic(englishLines: List<String>): Result<List<String>>
}

class PlaceholderTranslationRepository : TranslationRepository {
    override val isPlaceholderBackend: Boolean = true

    private val sampleDictionary = mapOf(
        "hello" to "مرحباً",
        "welcome" to "أهلاً وسهلاً بكم",
        "welcome everyone" to "أهلاً وسهلاً بالجميع",
        "watch this" to "شاهدوا هذا",
        "wait for the end" to "انتظروا حتى النهاية",
        "don't look back" to "لا تنظر إلى الخلف",
        "follow for more" to "تابعوني للمزيد",
        "subscribe now" to "اشترك الآن",
        "this changes everything" to "هذا يغير كل شيء",
        "what happened next" to "ماذا حدث بعد ذلك؟",
        "thank you for watching" to "شكراً لمشاهدتكم"
    )

    override suspend fun translateEnglishToArabic(englishLines: List<String>): Result<List<String>> {
        delay(350)
        val translated = englishLines.map { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                ""
            } else {
                val matched = sampleDictionary[trimmed.lowercase().trimEnd('.', '!', '?')]
                if (matched != null) {
                    "$matched (ترجمة تجريبية)"
                } else {
                    "ترجمة تجريبية: \"$trimmed\" — فعّل Firebase للترجمة الاحترافية"
                }
            }
        }
        return Result.success(translated)
    }
}
