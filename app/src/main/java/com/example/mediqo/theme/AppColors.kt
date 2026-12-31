package com.example.mediqo.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * MEDIQO design system colour tokens for both Light and Dark themes.
 */
object AppColors {
    // Brand colors
    val PrimaryPurple = Color(0xFF7650D8)
    val PrimaryPurpleLight = Color(0xFF9B7CF0)
    val PrimaryPurpleDark = Color(0xFF5D39B8)
    val DeepPurple = Color(0xFF30205E)
    val LightLavender = Color(0xFFEDE6FF)
    val SoftLavender = Color(0xFFF4F0FF)
    val LavenderBorder = Color(0xFFDDD2FB)

    // Light Neutral surfaces & text
    val Background = Color(0xFFF7F7FB)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceVariant = Color(0xFFF0EFF7)
    val Border = Color(0xFFE5E4EE)
    val Divider = Color(0xFFECEBF4)

    val TextPrimary = Color(0xFF1F1937)
    val TextSecondary = Color(0xFF6B6582)
    val TextMuted = Color(0xFF9892AE)
    val TextOnPurple = Color(0xFFFFFFFF)
    val TextOnLavender = Color(0xFF4A2E96)

    // Dark Neutral surfaces & text (high-contrast deep black-purple)
    val DarkBackground = Color(0xFF090812)
    val DarkSurface = Color(0xFF12101E)
    val DarkSurfaceVariant = Color(0xFF1B1830)
    val DarkBorder = Color(0xFF2E284B)
    val DarkDivider = Color(0xFF25203D)
    val DarkTextPrimary = Color(0xFFFFFFFF)
    val DarkTextSecondary = Color(0xFFD0CBDE)
    val DarkTextMuted = Color(0xFFA49DB8)
    val DarkLavenderContainer = Color(0xFF25203D)

    // Semantic statuses
    val SuccessGreen = Color(0xFF22A06B)
    val SuccessGreenBg = Color(0xFFE6F6EF)
    val SuccessGreenDarkBg = Color(0xFF143528)
    val WarningOrange = Color(0xFFF0A43A)
    val WarningOrangeBg = Color(0xFFFEF3DC)
    val WarningOrangeDarkBg = Color(0xFF3A2A12)
    val ErrorRed = Color(0xFFE34D59)
    val ErrorRedBg = Color(0xFFFDECEC)
    val ErrorRedDarkBg = Color(0xFF3D1A1E)
    val InfoBlue = Color(0xFF4788E8)
    val InfoBlueBg = Color(0xFFEAF2FE)
    val InfoBlueDarkBg = Color(0xFF172B47)

    // Glass surface tokens
    val GlassLightSurface = Color(0xCCFFFFFF)
    val GlassLightBorder = Color(0x99FFFFFF)
    val GlassLightHighlight = Color(0x66FFFFFF)
    val GlassDarkSurface = Color(0xCC1B1830)
    val GlassDarkBorder = Color(0x4DA78BFA)
    val GlassDarkHighlight = Color(0x26C4B5FD)

    // Chart series palette
    val ChartSeries = listOf(
        PrimaryPurple,
        SuccessGreen,
        WarningOrange,
        InfoBlue,
        DeepPurple,
        ErrorRed
    )

    // Gradients
    val PurpleHeroGradient = Brush.linearGradient(
        colors = listOf(DeepPurple, PrimaryPurple)
    )
    val VerticalPurpleHeaderGradient = Brush.verticalGradient(
        colors = listOf(DeepPurple, Color(0xFF5435A8), PrimaryPurple)
    )
    val LavenderCardGradient = Brush.linearGradient(
        colors = listOf(LightLavender, Color(0xFFF9F7FF))
    )
    val LightBackdropGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFF1EDFF),
            Background,
            Color(0xFFF3F6FD)
        )
    )
    val DarkBackdropGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF1A1530),
            DarkBackground,
            Color(0xFF111524)
        )
    )
}
