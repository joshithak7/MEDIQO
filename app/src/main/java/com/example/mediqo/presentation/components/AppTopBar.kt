package com.example.mediqo.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import com.example.mediqo.theme.LocalGlassTokens

/**
 * Branded MEDIQO Liquid Glass header bar with reflective edge border and status-bar insets.
 */
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null,
    purpleStyle: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val glass = LocalGlassTokens.current
    val headerShape = if (purpleStyle) {
        RoundedCornerShape(bottomStart = AppDimensions.RadiusXXL, bottomEnd = AppDimensions.RadiusXXL)
    } else {
        RoundedCornerShape(0.dp)
    }
    val bgBrush = if (purpleStyle) {
        AppColors.PurpleHeroGradient
    } else {
        Brush.verticalGradient(listOf(glass.navSurface, glass.surface))
    }
    val contentColor = if (purpleStyle) Color.White else glass.textPrimary
    val subtitleColor = if (purpleStyle) AppColors.LightLavender else glass.textSecondary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (purpleStyle) 10.dp else 4.dp,
                shape = headerShape,
                ambientColor = AppColors.PrimaryPurple.copy(alpha = 0.25f),
                spotColor = AppColors.PrimaryPurple.copy(alpha = 0.25f)
            ),
        color = Color.Transparent,
        shape = headerShape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .border(
                    width = if (purpleStyle) 1.dp else 0.5.dp,
                    color = if (purpleStyle) Color.White.copy(alpha = 0.18f) else glass.border,
                    shape = headerShape
                )
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = AppDimensions.SpaceSM, vertical = AppDimensions.SpaceSM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (purpleStyle) Color.White.copy(alpha = 0.16f) else glass.surface
                        )
                        .border(
                            width = 1.dp,
                            color = if (purpleStyle) Color.White.copy(alpha = 0.28f) else glass.border,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
            } else {
                Spacer(modifier = Modifier.width(AppDimensions.SpaceXS))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = AppTypography.HeadlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = AppTypography.BodySmall,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}
