package com.example.mediqo.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography

@Composable
fun AppStatusBadge(
    label: String,
    textColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = true
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(AppDimensions.RadiusPill))
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(textColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = AppTypography.LabelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun AppSuccessBadge(label: String, modifier: Modifier = Modifier) {
    AppStatusBadge(label, AppColors.SuccessGreen, AppColors.SuccessGreenBg, modifier)
}

@Composable
fun AppWarningBadge(label: String, modifier: Modifier = Modifier) {
    AppStatusBadge(label, AppColors.WarningOrange, AppColors.WarningOrangeBg, modifier)
}

@Composable
fun AppErrorBadge(label: String, modifier: Modifier = Modifier) {
    AppStatusBadge(label, AppColors.ErrorRed, AppColors.ErrorRedBg, modifier)
}

@Composable
fun AppLavenderBadge(label: String, modifier: Modifier = Modifier, showDot: Boolean = false) {
    AppStatusBadge(label, AppColors.TextOnLavender, AppColors.LightLavender, modifier, showDot)
}

@Composable
fun AppInfoBadge(label: String, modifier: Modifier = Modifier, showDot: Boolean = false) {
    AppStatusBadge(label, AppColors.InfoBlue, AppColors.InfoBlueBg, modifier, showDot)
}
