package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Clean Pure Pitch-Dark Palette (Reference-inspired ultra-minimal aesthetic)
val SonivraPrimaryBg = Color(0xFF0B0C0E)
val SonivraAmoledBg = Color(0xFF000000)
val SonivraSecondaryBg = Color(0xFF131518)
val SonivraCardBg = Color(0xFF1A1C20)
val SonivraElevatedSurface = Color(0xFF23262B)

// Crisp Vibrant Accents (Default: Emerald Green like reference, customizable in Settings)
val SonivraPrimaryAccent = Color(0xFF22C55E)
val SonivraSecondaryAccent = Color(0xFF1ED760)
val SonivraHighlight = Color(0xFF4ADE80)

// Typography Colors (Dark)
val SonivraPrimaryText = Color(0xFFFFFFFF)
val SonivraSecondaryText = Color(0xFF9CA3AF)
val SonivraMutedText = Color(0xFF6B7280)

// Borders & Dividers
val SonivraDivider = Color(0xFF23262C)
val SonivraHairlineBorder = Color(0x18FFFFFF)

// Semantic Status
val SonivraSuccess = Color(0xFF22C55E)
val SonivraWarning = Color(0xFFF4B85B)
val SonivraError = Color(0xFFF16D7A)

// Refined Light Palette
val SonivraLightBg = Color(0xFFF6F7F9)
val SonivraLightSecondaryBg = Color(0xFFECEEF2)
val SonivraLightCardBg = Color(0xFFFFFFFF)
val SonivraLightElevated = Color(0xFFF1F3F6)
val SonivraLightPrimaryText = Color(0xFF111318)
val SonivraLightSecondaryText = Color(0xFF4B5563)
val SonivraLightMutedText = Color(0xFF6B7280)
val SonivraLightDivider = Color(0xFFE2E6EC)

enum class ThemeMode(val label: String) {
    DARK("Dark Mode"),
    AMOLED("AMOLED Black"),
    LIGHT("Light Mode")
}

enum class AccentPreset(
    val label: String,
    val primary: Color,
    val secondary: Color,
    val highlight: Color
) {
    EMERALD_PULSE(
        label = "Emerald Green",
        primary = Color(0xFF22C55E),
        secondary = Color(0xFF1ED760),
        highlight = Color(0xFF4ADE80)
    ),
    ELECTRIC_VIOLET(
        label = "Electric Violet",
        primary = Color(0xFF7567FF),
        secondary = Color(0xFF22C8E5),
        highlight = Color(0xFFA78BFA)
    ),
    SAPPHIRE_CYAN(
        label = "Sapphire Cyan",
        primary = Color(0xFF2B7FFF),
        secondary = Color(0xFF22C8E5),
        highlight = Color(0xFF7DD3FC)
    ),
    AURORA_ROSE(
        label = "Aurora Rose",
        primary = Color(0xFFEC4899),
        secondary = Color(0xFFA855F7),
        highlight = Color(0xFFF472B6)
    ),
    SOLAR_AMBER(
        label = "Solar Amber",
        primary = Color(0xFFF59E0B),
        secondary = Color(0xFFEF4444),
        highlight = Color(0xFFFCD34D)
    )
}

object SonivraGradients {
    fun brandAccent(primary: Color, secondary: Color): Brush =
        Brush.linearGradient(listOf(primary, secondary))
}
