package com.example.mediqo.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("Follow System")
}

@Immutable
data class GlassTokens(
    val isDark: Boolean,
    val surface: Color,
    val elevatedSurface: Color,
    val border: Color,
    val subtleBorder: Color,
    val innerHighlight: Color,
    val backdropBrush: Brush,
    val glowColor: Color,
    val navSurface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

val LocalGlassTokens = staticCompositionLocalOf {
    LightGlassTokens
}

private val LightGlassTokens = GlassTokens(
    isDark = false,
    surface = AppColors.GlassLightSurface,
    elevatedSurface = Color(0xE6FFFFFF),
    border = AppColors.LavenderBorder.copy(alpha = 0.65f),
    subtleBorder = AppColors.Border.copy(alpha = 0.55f),
    innerHighlight = AppColors.GlassLightHighlight,
    backdropBrush = AppColors.LightBackdropGradient,
    glowColor = AppColors.PrimaryPurple.copy(alpha = 0.14f),
    navSurface = Color(0xE0FFFFFF),
    textPrimary = AppColors.TextPrimary,
    textSecondary = AppColors.TextSecondary,
    textMuted = AppColors.TextMuted
)

private val DarkGlassTokens = GlassTokens(
    isDark = true,
    surface = AppColors.GlassDarkSurface,
    elevatedSurface = Color(0xD925253A),
    border = AppColors.GlassDarkBorder,
    subtleBorder = AppColors.DarkBorder.copy(alpha = 0.7f),
    innerHighlight = AppColors.GlassDarkHighlight,
    backdropBrush = AppColors.DarkBackdropGradient,
    glowColor = AppColors.PrimaryPurpleLight.copy(alpha = 0.22f),
    navSurface = Color(0xDC1A1A29),
    textPrimary = AppColors.DarkTextPrimary,
    textSecondary = AppColors.DarkTextSecondary,
    textMuted = AppColors.DarkTextMuted
)

private val MediQOLightColorScheme = lightColorScheme(
    primary = AppColors.PrimaryPurple,
    onPrimary = AppColors.TextOnPurple,
    primaryContainer = AppColors.LightLavender,
    onPrimaryContainer = AppColors.DeepPurple,
    secondary = AppColors.DeepPurple,
    onSecondary = AppColors.TextOnPurple,
    secondaryContainer = AppColors.SoftLavender,
    onSecondaryContainer = AppColors.TextOnLavender,
    tertiary = AppColors.SuccessGreen,
    onTertiary = AppColors.Surface,
    tertiaryContainer = AppColors.SuccessGreenBg,
    onTertiaryContainer = AppColors.SuccessGreen,
    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Surface,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.SurfaceVariant,
    onSurfaceVariant = AppColors.TextSecondary,
    surfaceContainerLowest = AppColors.Surface,
    surfaceContainerLow = AppColors.Surface,
    surfaceContainer = AppColors.SoftLavender,
    surfaceContainerHigh = AppColors.LightLavender,
    surfaceContainerHighest = AppColors.SurfaceVariant,
    outline = AppColors.Border,
    outlineVariant = AppColors.Divider,
    error = AppColors.ErrorRed,
    onError = AppColors.Surface,
    errorContainer = AppColors.ErrorRedBg,
    onErrorContainer = AppColors.ErrorRed
)

private val MediQODarkColorScheme = darkColorScheme(
    primary = AppColors.PrimaryPurpleLight,
    onPrimary = AppColors.DeepPurple,
    primaryContainer = AppColors.DarkLavenderContainer,
    onPrimaryContainer = AppColors.LightLavender,
    secondary = AppColors.PrimaryPurple,
    onSecondary = AppColors.TextOnPurple,
    secondaryContainer = AppColors.DarkSurfaceVariant,
    onSecondaryContainer = AppColors.DarkTextPrimary,
    tertiary = AppColors.SuccessGreen,
    onTertiary = AppColors.DarkBackground,
    tertiaryContainer = AppColors.SuccessGreenDarkBg,
    onTertiaryContainer = AppColors.SuccessGreen,
    background = AppColors.DarkBackground,
    onBackground = AppColors.DarkTextPrimary,
    surface = AppColors.DarkSurface,
    onSurface = AppColors.DarkTextPrimary,
    surfaceVariant = AppColors.DarkSurfaceVariant,
    onSurfaceVariant = AppColors.DarkTextSecondary,
    surfaceContainerLowest = AppColors.DarkBackground,
    surfaceContainerLow = AppColors.DarkSurface,
    surfaceContainer = AppColors.DarkSurfaceVariant,
    surfaceContainerHigh = AppColors.DarkLavenderContainer,
    surfaceContainerHighest = Color(0xFF332954),
    outline = AppColors.DarkBorder,
    outlineVariant = AppColors.DarkDivider,
    error = AppColors.ErrorRed,
    onError = Color.White,
    errorContainer = AppColors.ErrorRedDarkBg,
    onErrorContainer = AppColors.ErrorRed
)

private val MediQOShapes = Shapes(
    small = RoundedCornerShape(AppDimensions.RadiusSM),
    medium = RoundedCornerShape(AppDimensions.RadiusMD),
    large = RoundedCornerShape(AppDimensions.RadiusLG),
    extraLarge = RoundedCornerShape(AppDimensions.RadiusXL)
)

@Composable
fun MediQOTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) MediQODarkColorScheme else MediQOLightColorScheme
    val glassTokens = if (isDark) DarkGlassTokens else LightGlassTokens

    CompositionLocalProvider(LocalGlassTokens provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography.MaterialTypography,
            shapes = MediQOShapes,
            content = content
        )
    }
}
