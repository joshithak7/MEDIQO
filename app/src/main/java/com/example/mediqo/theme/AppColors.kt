package com.example.mediqo.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * MEDIQO design system colour tokens matching the Figma specification.
 */
object AppColors {
    // Brand colors
    val PrimaryPurple = Color(0xFF7650D8)
    val PrimaryPurpleDark = Color(0xFF5D39B8)
    val DeepPurple = Color(0xFF30205E)
    val LightLavender = Color(0xFFEDE6FF)
    val SoftLavender = Color(0xFFF4F0FF)
    val LavenderBorder = Color(0xFFDDD2FB)

    // Neutral surfaces & text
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

    // Semantic statuses
    val SuccessGreen = Color(0xFF22A06B)
    val SuccessGreenBg = Color(0xFFE6F6EF)
    val WarningOrange = Color(0xFFF59E0B)
    val WarningOrangeBg = Color(0xFFFEF3DC)
    val ErrorRed = Color(0xFFE5484D)
    val ErrorRedBg = Color(0xFFFDECEC)
    val InfoBlue = Color(0xFF3B82F6)
    val InfoBlueBg = Color(0xFFEAF2FE)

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
}
