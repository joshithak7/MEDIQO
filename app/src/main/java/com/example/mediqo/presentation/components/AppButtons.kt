package com.example.mediqo.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography

@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    height: Dp = AppDimensions.ButtonHeight,
    containerColor: Color = AppColors.PrimaryPurple,
    contentColor: Color = AppColors.TextOnPurple
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(AppDimensions.RadiusMD),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.4f),
            disabledContentColor = contentColor.copy(alpha = 0.8f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = AppDimensions.ElevationSM,
            pressedElevation = AppDimensions.ElevationNone
        ),
        contentPadding = PaddingValues(horizontal = AppDimensions.SpaceMD)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
            Spacer(modifier = Modifier.width(AppDimensions.SpaceXS))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(AppDimensions.IconSM)
            )
            Spacer(modifier = Modifier.width(AppDimensions.SpaceXS))
        }
        Text(
            text = text,
            style = AppTypography.LabelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AppSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = AppDimensions.ButtonHeight,
    borderColor: Color = AppColors.PrimaryPurple,
    contentColor: Color = AppColors.PrimaryPurple
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(AppDimensions.RadiusMD),
        border = BorderStroke(AppDimensions.BorderThin, if (enabled) borderColor else AppColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = contentColor,
            disabledContentColor = AppColors.TextMuted
        ),
        contentPadding = PaddingValues(horizontal = AppDimensions.SpaceMD)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(AppDimensions.IconSM)
                )
                Spacer(modifier = Modifier.width(AppDimensions.SpaceXS))
            }
            Text(
                text = text,
                style = AppTypography.LabelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AppLavenderButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = AppDimensions.ButtonHeightSmall
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height),
        shape = RoundedCornerShape(AppDimensions.RadiusMD),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = AppColors.LightLavender,
            contentColor = AppColors.TextOnLavender
        ),
        contentPadding = PaddingValues(horizontal = AppDimensions.SpaceMD)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(AppDimensions.IconSM)
            )
            Spacer(modifier = Modifier.width(AppDimensions.SpaceXS))
        }
        Text(
            text = text,
            style = AppTypography.LabelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AppDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    outlined: Boolean = false
) {
    if (outlined) {
        AppSecondaryButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            icon = icon,
            borderColor = AppColors.ErrorRed,
            contentColor = AppColors.ErrorRed
        )
    } else {
        AppPrimaryButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            icon = icon,
            containerColor = AppColors.ErrorRed,
            contentColor = AppColors.Surface
        )
    }
}

@Composable
fun AppTextActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = AppColors.PrimaryPurple
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = AppDimensions.SpaceXS, vertical = AppDimensions.SpaceXXS)
    ) {
        Text(
            text = text,
            style = AppTypography.LabelLarge,
            color = color
        )
    }
}
