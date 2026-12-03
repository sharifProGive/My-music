package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class SonivraExtendedColors(
    val primaryBg: Color,
    val secondaryBg: Color,
    val cardBg: Color,
    val elevatedSurface: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val highlight: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val divider: Color,
    val hairlineBorder: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val isDark: Boolean,
    val isAmoled: Boolean
)

val LocalSonivraColors = staticCompositionLocalOf {
    SonivraExtendedColors(
        primaryBg = SonivraPrimaryBg,
        secondaryBg = SonivraSecondaryBg,
        cardBg = SonivraCardBg,
        elevatedSurface = SonivraElevatedSurface,
        accentPrimary = SonivraPrimaryAccent,
        accentSecondary = SonivraSecondaryAccent,
        highlight = SonivraHighlight,
        primaryText = SonivraPrimaryText,
        secondaryText = SonivraSecondaryText,
        mutedText = SonivraMutedText,
        divider = SonivraDivider,
        hairlineBorder = SonivraHairlineBorder,
        success = SonivraSuccess,
        warning = SonivraWarning,
        error = SonivraError,
        isDark = true,
        isAmoled = false
    )
}

val LocalReducedMotion = staticCompositionLocalOf { false }

val SonivraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SonivraTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentPreset: AccentPreset = AccentPreset.EMERALD_PULSE,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = themeMode != ThemeMode.LIGHT
    val isAmoled = themeMode == ThemeMode.AMOLED

    val primaryBg = when (themeMode) {
        ThemeMode.DARK -> SonivraPrimaryBg
        ThemeMode.AMOLED -> SonivraAmoledBg
        ThemeMode.LIGHT -> SonivraLightBg
    }
    val secondaryBg = when (themeMode) {
        ThemeMode.DARK -> SonivraSecondaryBg
        ThemeMode.AMOLED -> Color(0xFF0A0A0C)
        ThemeMode.LIGHT -> SonivraLightSecondaryBg
    }
    val cardBg = when (themeMode) {
        ThemeMode.DARK -> SonivraCardBg
        ThemeMode.AMOLED -> Color(0xFF141517)
        ThemeMode.LIGHT -> SonivraLightCardBg
    }
    val elevatedBg = when (themeMode) {
        ThemeMode.DARK -> SonivraElevatedSurface
        ThemeMode.AMOLED -> Color(0xFF222428)
        ThemeMode.LIGHT -> SonivraLightElevated
    }

    val extendedColors = SonivraExtendedColors(
        primaryBg = primaryBg,
        secondaryBg = secondaryBg,
        cardBg = cardBg,
        elevatedSurface = elevatedBg,
        accentPrimary = accentPreset.primary,
        accentSecondary = accentPreset.secondary,
        highlight = accentPreset.highlight,
        primaryText = if (isDark) SonivraPrimaryText else SonivraLightPrimaryText,
        secondaryText = if (isDark) SonivraSecondaryText else SonivraLightSecondaryText,
        mutedText = if (isDark) SonivraMutedText else SonivraLightMutedText,
        divider = if (isDark) SonivraDivider else SonivraLightDivider,
        hairlineBorder = if (isDark) SonivraHairlineBorder else Color(0x1F0E1324),
        success = SonivraSuccess,
        warning = SonivraWarning,
        error = SonivraError,
        isDark = isDark,
        isAmoled = isAmoled
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accentPreset.primary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.primary.copy(alpha = 0.22f),
            onPrimaryContainer = accentPreset.highlight,
            secondary = accentPreset.secondary,
            onSecondary = Color(0xFF04131B),
            secondaryContainer = accentPreset.secondary.copy(alpha = 0.18f),
            onSecondaryContainer = accentPreset.secondary,
            tertiary = accentPreset.highlight,
            background = primaryBg,
            onBackground = SonivraPrimaryText,
            surface = cardBg,
            onSurface = SonivraPrimaryText,
            surfaceVariant = elevatedBg,
            onSurfaceVariant = SonivraSecondaryText,
            outline = SonivraDivider,
            outlineVariant = SonivraHairlineBorder,
            error = SonivraError,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accentPreset.primary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.primary.copy(alpha = 0.14f),
            onPrimaryContainer = accentPreset.primary,
            secondary = accentPreset.secondary,
            onSecondary = Color.White,
            secondaryContainer = accentPreset.secondary.copy(alpha = 0.14f),
            onSecondaryContainer = Color(0xFF0A4D5C),
            tertiary = accentPreset.highlight,
            background = SonivraLightBg,
            onBackground = SonivraLightPrimaryText,
            surface = SonivraLightCardBg,
            onSurface = SonivraLightPrimaryText,
            surfaceVariant = SonivraLightElevated,
            onSurfaceVariant = SonivraLightSecondaryText,
            outline = SonivraLightDivider,
            outlineVariant = Color(0x1F0E1324),
            error = SonivraError,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalSonivraColors provides extendedColors,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SonivraTypography,
            shapes = SonivraShapes,
            content = content
        )
    }
}

object SonivraThemeTokens {
    val colors: SonivraExtendedColors
        @Composable get() = LocalSonivraColors.current
}
