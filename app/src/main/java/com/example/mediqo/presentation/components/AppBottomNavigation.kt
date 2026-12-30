package com.example.mediqo.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography

enum class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String
) {
    HOME("Home", Icons.Rounded.Home, "dashboard/main"),
    INVENTORY("Inventory", Icons.Rounded.Medication, "inventory/overview"),
    SCAN("Scan", Icons.Rounded.DocumentScanner, "prescription/camera"),
    BILLING("Billing", Icons.AutoMirrored.Rounded.ReceiptLong, "billing/create"),
    MORE("More", Icons.Rounded.GridView, "more")
}

@Composable
fun AppBottomNavigation(
    currentRoute: String?,
    onItemSelected: (BottomNavItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AppColors.Surface,
        shadowElevation = AppDimensions.ElevationLG,
        shape = RoundedCornerShape(topStart = AppDimensions.RadiusXL, topEnd = AppDimensions.RadiusXL)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(AppDimensions.BottomNavHeight)
                .padding(horizontal = AppDimensions.SpaceXS),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem.entries.forEach { item ->
                val isSelected = isBottomItemSelected(item, currentRoute)
                val isScan = item == BottomNavItem.SCAN

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(AppDimensions.RadiusMD))
                        .semantics(mergeDescendants = true) {}
                        .clickable(
                            role = Role.Tab,
                            onClick = { onItemSelected(item) }
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (isScan) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) AppColors.DeepPurple else AppColors.PrimaryPurple
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = AppColors.Surface,
                                modifier = Modifier.size(AppDimensions.IconMD)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(AppDimensions.RadiusPill))
                                .background(
                                    if (isSelected) AppColors.LightLavender else AppColors.Surface
                                )
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (isSelected) AppColors.PrimaryPurple else AppColors.TextMuted,
                                modifier = Modifier.size(AppDimensions.IconMD)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = AppTypography.LabelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected || isScan) AppColors.PrimaryPurple else AppColors.TextMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun isBottomItemSelected(item: BottomNavItem, route: String?): Boolean {
    if (route == null) return false
    return when (item) {
        BottomNavItem.HOME -> route.startsWith("dashboard/")
        BottomNavItem.INVENTORY -> route.startsWith("inventory/")
        BottomNavItem.SCAN -> route.startsWith("prescription/")
        BottomNavItem.BILLING -> route.startsWith("billing/")
        BottomNavItem.MORE -> route == "more" ||
            route.startsWith("expiry/") ||
            route.startsWith("lowstock/") ||
            route.startsWith("supplier/") ||
            route.startsWith("purchase/") ||
            route.startsWith("analytics/") ||
            route.startsWith("settings/")
    }
}
