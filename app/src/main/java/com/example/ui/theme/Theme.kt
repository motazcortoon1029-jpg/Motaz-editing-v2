package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.StudioSettings
import com.example.data.model.CustomFontEntry
import com.example.data.model.FontCatalog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor

private val MotazStudioColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = StudioObsidian,
    primaryContainer = AmberGoldContainer,
    onPrimaryContainer = AmberGold,
    secondary = CyanWave,
    onSecondary = StudioObsidian,
    secondaryContainer = CyanWaveContainer,
    onSecondaryContainer = CyanWave,
    tertiary = CoralRecord,
    onTertiary = CrispWhite,
    tertiaryContainer = CoralRecordContainer,
    onTertiaryContainer = CoralRecord,
    background = StudioObsidian,
    onBackground = CrispWhite,
    surface = StudioCharcoal,
    onSurface = CrispWhite,
    surfaceVariant = StudioElevated,
    onSurfaceVariant = SlateMuted,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = CoralRecord,
    onError = CrispWhite
)

private val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

val LocalCustomFonts = staticCompositionLocalOf<List<CustomFontEntry>> { emptyList() }
val LocalStudioSettings = staticCompositionLocalOf { StudioSettings() }

@Composable
fun MotazEditingTheme(
    settings: StudioSettings = StudioSettings(),
    content: @Composable () -> Unit
) {
    val activeArabicFamily = remember(settings.appArabicFontId, settings.customFonts) {
        FontCatalog.resolveComposeFontFamily(
            fontId = settings.appArabicFontId,
            customFonts = settings.customFonts,
            fallback = ArabicFontFamily
        )
    }
    val activeEnglishFamily = remember(settings.appEnglishFontId, settings.customFonts) {
        FontCatalog.resolveComposeFontFamily(
            fontId = settings.appEnglishFontId,
            customFonts = settings.customFonts,
            fallback = BodyFontFamily
        )
    }

    val typography = remember(settings.language, activeArabicFamily, activeEnglishFamily) {
        when (settings.language) {
            AppLanguage.ARABIC -> buildStudioTypography(
                displayFamily = activeArabicFamily,
                bodyFamily = activeArabicFamily
            )
            AppLanguage.ENGLISH -> buildStudioTypography(
                displayFamily = activeEnglishFamily,
                bodyFamily = activeEnglishFamily
            )
        }
    }

    val layoutDirection = if (settings.language == AppLanguage.ARABIC) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    val strings = remember(settings.language) { stringsFor(settings.language) }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides strings,
        LocalCustomFonts provides settings.customFonts,
        LocalStudioSettings provides settings
    ) {
        MaterialTheme(
            colorScheme = MotazStudioColorScheme,
            typography = typography,
            shapes = StudioShapes,
            content = content
        )
    }
}
