package com.example.mediqo.presentation.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography

/**
 * Branded MEDIQO purple header bar with edge-to-edge status bar inset handling.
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
    val bgModifier = if (purpleStyle) {
        Modifier.background(AppColors.PurpleHeroGradient)
    } else {
        Modifier.background(AppColors.Surface)
    }
    val contentColor = if (purpleStyle) AppColors.TextOnPurple else AppColors.TextPrimary
    val subtitleColor = if (purpleStyle) AppColors.LightLavender else AppColors.TextSecondary

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.Transparent,
        shadowElevation = if (purpleStyle) AppDimensions.ElevationSM else AppDimensions.ElevationXS,
        shape = if (purpleStyle) {
            RoundedCornerShape(bottomStart = AppDimensions.RadiusXL, bottomEnd = AppDimensions.RadiusXL)
        } else {
            RoundedCornerShape(0.dp)
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(bgModifier)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = AppDimensions.SpaceSM, vertical = AppDimensions.SpaceSM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(AppDimensions.MinTouchTarget)
                        .clip(CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = contentColor
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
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
