package com.example.mediqo.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import com.example.mediqo.theme.LocalGlassTokens

/**
 * Multi-layered radial + linear gradient backdrop that adapts to Light and Dark modes.
 */
@Composable
fun GlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.backdropBrush)
    ) {
        // Soft ambient purple glow orb in the top-end corner
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopEnd)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.glowColor, Color.Transparent)
                    )
                )
        )
        // Subtle secondary glow near bottom-start
        Box(
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.BottomStart)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AppColors.InfoBlue.copy(alpha = if (glass.isDark) 0.12f else 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

/**
 * Core translucent Glassmorphism card with illuminated border, inner highlight, and press micro-interaction.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = AppDimensions.RadiusLG,
    elevated: Boolean = false,
    accentBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = AppDimensions.CardPadding,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.985f else 1f,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "glassCardScale"
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentBorder ?: glass.border,
            glass.subtleBorder
        )
    )

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else Modifier

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .shadow(
                elevation = if (elevated) 10.dp else 4.dp,
                shape = shape,
                ambientColor = AppColors.PrimaryPurple.copy(alpha = if (glass.isDark) 0.25f else 0.10f),
                spotColor = AppColors.PrimaryPurple.copy(alpha = if (glass.isDark) 0.25f else 0.10f)
            )
            .clip(shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(clickableModifier),
        color = if (elevated) glass.elevatedSurface else glass.surface,
        shape = shape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(glass.innerHighlight, Color.Transparent),
                        endY = 90f
                    )
                )
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Primary gradient action button with subtle press scale and loading state.
 */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.97f else 1f,
        animationSpec = tween(110),
        label = "gradientBtnScale"
    )
    val shape = RoundedCornerShape(AppDimensions.RadiusMD)
    val brush = if (enabled) {
        AppColors.PurpleHeroGradient
    } else {
        SolidColor(MaterialTheme.colorScheme.outlineVariant)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(AppDimensions.ButtonHeight)
            .scale(scale)
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = shape,
                ambientColor = AppColors.PrimaryPurple.copy(alpha = 0.35f),
                spotColor = AppColors.PrimaryPurple.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(brush)
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = AppDimensions.SpaceMD),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.5.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(AppDimensions.IconSM)
                    )
                    Spacer(modifier = Modifier.width(AppDimensions.SpaceXS))
                }
                Text(
                    text = text,
                    style = AppTypography.LabelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Translucent glass secondary button.
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val glass = LocalGlassTokens.current
    val shape = RoundedCornerShape(AppDimensions.RadiusMD)
    Surface(
        modifier = modifier
            .height(AppDimensions.ButtonHeightSmall)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = glass.surface,
        border = BorderStroke(1.dp, glass.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppDimensions.SpaceMD),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(AppDimensions.IconSM)
                )
                Spacer(modifier = Modifier.width(AppDimensions.SpaceXS))
            }
            Text(
                text = text,
                style = AppTypography.LabelLarge,
                color = if (enabled) MaterialTheme.colorScheme.primary else glass.textMuted
            )
        }
    }
}

/**
 * Frosted glass search bar with animated focus/clear control.
 */
@Composable
fun GlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search medicines, batches, suppliers...",
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val shape = RoundedCornerShape(AppDimensions.RadiusPill)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = shape,
        color = glass.elevatedSurface,
        border = BorderStroke(1.dp, glass.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AppDimensions.SpaceMD),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(AppDimensions.IconMD)
            )
            Spacer(modifier = Modifier.width(AppDimensions.SpaceXS))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = AppTypography.BodyMedium,
                        color = glass.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = AppTypography.BodyMedium.copy(color = glass.textPrimary),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = glass.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Animated glass filter chip for status, category, and date filtering.
 */
@Composable
fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val glass = LocalGlassTokens.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else glass.surface,
        animationSpec = tween(180),
        label = "chipBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else glass.textSecondary,
        animationSpec = tween(180),
        label = "chipText"
    )
    val shape = RoundedCornerShape(AppDimensions.RadiusPill)

    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, if (selected) Color.Transparent else glass.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = AppTypography.LabelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Frosted glass dialog container.
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    Dialog(onDismissRequest = onDismissRequest) {
        GlassCard(
            cornerRadius = AppDimensions.RadiusXL,
            elevated = true,
            contentPadding = AppDimensions.SpaceLG
        ) {
            Text(
                text = title,
                style = AppTypography.TitleLarge.copy(fontWeight = FontWeight.Bold),
                color = glass.textPrimary
            )
            Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
            content()
            Spacer(modifier = Modifier.height(AppDimensions.SpaceLG))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

/**
 * Floating glass action button with purple glow.
 */
@Composable
fun GlassFloatingActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(56.dp)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = AppColors.PrimaryPurple.copy(alpha = 0.4f),
                spotColor = AppColors.PrimaryPurple.copy(alpha = 0.4f)
            )
            .clip(shape)
            .background(AppColors.PurpleHeroGradient)
            .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

/**
 * Theme-aware shimmer loading placeholder card.
 */
@Composable
fun ShimmerLoadingCard(
    modifier: Modifier = Modifier,
    height: Dp = 88.dp
) {
    val glass = LocalGlassTokens.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )
    val base = if (glass.isDark) Color(0xFF252536) else Color(0xFFECEAF5)
    val highlight = if (glass.isDark) Color(0xFF34344C) else Color(0xFFF9F8FD)
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translate - 200f, 0f),
        end = Offset(translate, 120f)
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(AppDimensions.RadiusLG))
            .background(brush)
    )
}
