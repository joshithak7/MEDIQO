package com.example.mediqo.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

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

private val MediQOShapes = Shapes(
    small = RoundedCornerShape(AppDimensions.RadiusSM),
    medium = RoundedCornerShape(AppDimensions.RadiusMD),
    large = RoundedCornerShape(AppDimensions.RadiusLG),
    extraLarge = RoundedCornerShape(AppDimensions.RadiusXL)
)

@Composable
fun MediQOTheme(
    content: @Composable () -> Unit
) {
    // MEDIQO enforces the exact Figma purple-and-white palette across all modules.
    MaterialTheme(
        colorScheme = MediQOLightColorScheme,
        typography = AppTypography.MaterialTypography,
        shapes = MediQOShapes,
        content = content
    )
}
