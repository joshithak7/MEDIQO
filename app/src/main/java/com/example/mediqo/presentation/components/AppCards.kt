package com.example.mediqo.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AppColors.Surface,
    borderColor: Color? = AppColors.Border.copy(alpha = 0.7f),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppDimensions.RadiusLG))
            .clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(AppDimensions.RadiusLG),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderColor?.let { BorderStroke(AppDimensions.BorderThin, it) },
        elevation = CardDefaults.cardElevation(defaultElevation = AppDimensions.ElevationXS)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimensions.RadiusXL),
        shadowElevation = AppDimensions.ElevationMD,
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
    AppCard(
        modifier = modifier,
        containerColor = AppColors.SoftLavender,
        borderColor = AppColors.LavenderBorder,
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
                    .background(accentBg),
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
            color = AppColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = AppTypography.BodySmall,
            color = AppColors.TextSecondary,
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
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = AppTypography.TitleLarge,
            color = AppColors.TextPrimary
        )
        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                style = AppTypography.LabelLarge,
                color = AppColors.PrimaryPurple,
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
    AppCard(
        modifier = modifier,
        containerColor = AppColors.Surface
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
                    .background(AppColors.LightLavender),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppColors.PrimaryPurple,
                    modifier = Modifier.size(AppDimensions.IconLG)
                )
            }
            Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
            Text(
                text = title,
                style = AppTypography.TitleLarge,
                color = AppColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(AppDimensions.SpaceXXS))
            Text(
                text = message,
                style = AppTypography.BodyMedium,
                color = AppColors.TextSecondary,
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
    AppCard(
        modifier = modifier,
        containerColor = AppColors.ErrorRedBg,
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
