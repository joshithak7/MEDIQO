package com.example.mediqo.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import com.example.mediqo.theme.LocalGlassTokens
import com.example.mediqo.theme.ThemeMode
import kotlinx.coroutines.launch

/**
 * Interactive Liquid Glass card with optional elastic drag/tilt spring-back and reflective edge sheen.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = AppDimensions.RadiusXL,
    enableDragResponse: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = AppDimensions.CardPadding,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquidPressScale"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val dragModifier = if (enableDragResponse) {
        Modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = {
                    scope.launch {
                        offsetX.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
                    }
                    scope.launch {
                        offsetY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
                    }
                },
                onDragCancel = {
                    scope.launch { offsetX.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
                    scope.launch { offsetY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
                }
            ) { change, dragAmount ->
                change.consume()
                scope.launch {
                    offsetX.snapTo((offsetX.value + dragAmount.x * 0.25f).coerceIn(-18f, 18f))
                    offsetY.snapTo((offsetY.value + dragAmount.y * 0.25f).coerceIn(-14f, 14f))
                }
            }
        }
    } else Modifier

    val reflectiveBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (glass.isDark) 0.34f else 0.9f),
            glass.border,
            AppColors.PrimaryPurple.copy(alpha = if (glass.isDark) 0.35f else 0.22f)
        )
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else Modifier

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = offsetX.value
                translationY = offsetY.value
                scaleX = pressScale
                scaleY = pressScale
                rotationY = (offsetX.value / 18f) * 3.5f
                rotationX = -(offsetY.value / 14f) * 2.5f
                cameraDistance = 12f * density
            }
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = AppColors.PrimaryPurple.copy(alpha = if (glass.isDark) 0.30f else 0.14f),
                spotColor = AppColors.PrimaryPurple.copy(alpha = if (glass.isDark) 0.30f else 0.14f)
            )
            .clip(shape)
            .border(1.dp, reflectiveBorder, shape)
            .then(dragModifier)
            .then(clickMod),
        color = glass.elevatedSurface,
        shape = shape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (glass.isDark) 0.10f else 0.55f),
                            Color.Transparent
                        ),
                        endY = 120f
                    )
                )
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Consistent MEDIQO glass icon badge with subtle gradient fill and luminous border.
 */
@Composable
fun GlassIconContainer(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val glass = LocalGlassTokens.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        tint.copy(alpha = if (glass.isDark) 0.28f else 0.16f),
                        tint.copy(alpha = if (glass.isDark) 0.12f else 0.06f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = tint.copy(alpha = if (glass.isDark) 0.38f else 0.22f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Interactive Liquid Glass theme preview card for Light, Dark, and Follow System.
 */
@Composable
fun ThemePreviewCard(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "themePreviewScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else LocalGlassTokens.current.border,
        animationSpec = tween(200),
        label = "themePreviewBorder"
    )

    val previewBg = when (mode) {
        ThemeMode.LIGHT -> Color(0xFFF3F0FF)
        ThemeMode.DARK -> Color(0xFF141320)
        ThemeMode.SYSTEM -> Color(0xFF3D3466)
    }
    val previewCard = when (mode) {
        ThemeMode.LIGHT -> Color(0xFFFFFFFF)
        ThemeMode.DARK -> Color(0xFF232236)
        ThemeMode.SYSTEM -> Color(0xFF5A4E8C)
    }
    val previewAccent = AppColors.PrimaryPurple

    val shape = RoundedCornerShape(AppDimensions.RadiusLG)
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = LocalGlassTokens.current.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Miniature visual screen illustration
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(previewBg)
                    .padding(6.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(previewAccent)
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(previewAccent.copy(alpha = 0.6f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(previewCard)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(previewCard.copy(alpha = 0.85f))
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = mode.label,
                style = AppTypography.LabelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else LocalGlassTokens.current.textSecondary,
                maxLines = 1
            )
        }
    }
}
