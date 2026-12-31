package com.example.mediqo.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import com.example.mediqo.theme.LocalGlassTokens

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalGlassTokens.current.surface,
    borderColor: Color? = LocalGlassTokens.current.border,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    val shape = RoundedCornerShape(AppDimensions.RadiusLG)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.985f else 1f,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "appCardScale"
    )
    val cardModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    } else {
        modifier.fillMaxWidth()
    }
    Card(
        modifier = cardModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderColor?.let { BorderStroke(AppDimensions.BorderThin, it) },
        elevation = CardDefaults.cardElevation(defaultElevation = AppDimensions.ElevationSM)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(glass.innerHighlight, Color.Transparent),
                        endY = 72f
                    )
                )
                .padding(AppDimensions.CardPadding),
            content = content
        )
    }
}

@Composable
fun AppGradientHeroCard(
    modifier: Modifier = Modifier,
    brush: Brush = AppColors.PurpleHeroGradient,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(AppDimensions.RadiusXL)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = AppColors.PrimaryPurple.copy(alpha = 0.3f),
                spotColor = AppColors.PrimaryPurple.copy(alpha = 0.3f)
            )
            .border(1.dp, Color.White.copy(alpha = 0.2f), shape),
        shape = shape,
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush)
                .padding(AppDimensions.SpaceLG),
            content = content
        )
    }
}

@Composable
fun AppLavenderCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    AppCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.72f else 0.85f),
        borderColor = glass.border,
        onClick = onClick,
        content = content
    )
}

@Composable
fun AppKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accentColor: Color = AppColors.PrimaryPurple,
    accentBg: Color = AppColors.LightLavender,
    onClick: (() -> Unit)? = null
) {
    val glass = LocalGlassTokens.current
    AppCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(AppDimensions.RadiusMD))
                    .background(if (glass.isDark) accentColor.copy(alpha = 0.2f) else accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(AppDimensions.IconMD)
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = AppTypography.LabelSmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
        Text(
            text = value,
            style = AppTypography.HeadlineMedium.copy(fontWeight = FontWeight.Bold),
            color = glass.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = AppTypography.BodySmall,
            color = glass.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AppSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val glass = LocalGlassTokens.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = AppTypography.TitleLarge,
            color = glass.textPrimary
        )
        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                style = AppTypography.LabelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(AppDimensions.RadiusSM))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun AppEmptyStateCard(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Inbox,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val glass = LocalGlassTokens.current
    AppCard(
        modifier = modifier,
        containerColor = glass.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AppDimensions.SpaceLG),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(AppDimensions.IconLG)
                )
            }
            Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
            Text(
                text = title,
                style = AppTypography.TitleLarge,
                color = glass.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(AppDimensions.SpaceXXS))
            Text(
                text = message,
                style = AppTypography.BodyMedium,
                color = glass.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(AppDimensions.SpaceMD))
                AppLavenderButton(text = actionLabel, onClick = onActionClick)
            }
        }
    }
}

@Composable
fun AppErrorStateCard(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    val glass = LocalGlassTokens.current
    AppCard(
        modifier = modifier,
        containerColor = if (glass.isDark) AppColors.ErrorRedDarkBg else AppColors.ErrorRedBg,
        borderColor = AppColors.ErrorRed.copy(alpha = 0.4f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = AppColors.ErrorRed,
                modifier = Modifier.size(AppDimensions.IconMD)
            )
            Spacer(modifier = Modifier.width(AppDimensions.SpaceSM))
            Text(
                text = message,
                style = AppTypography.BodyMedium,
                color = AppColors.ErrorRed,
                modifier = Modifier.weight(1f)
            )
        }
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
            AppDangerButton(text = "Retry", onClick = onRetry, outlined = true)
        }
    }
}
