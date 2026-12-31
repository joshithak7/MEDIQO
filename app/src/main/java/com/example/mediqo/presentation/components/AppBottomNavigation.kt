package com.example.mediqo.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import com.example.mediqo.theme.LocalGlassTokens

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
    val glass = LocalGlassTokens.current
    val navShape = RoundedCornerShape(AppDimensions.RadiusXXL)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = navShape,
                    ambientColor = AppColors.PrimaryPurple.copy(alpha = if (glass.isDark) 0.35f else 0.16f),
                    spotColor = AppColors.PrimaryPurple.copy(alpha = if (glass.isDark) 0.35f else 0.16f)
                ),
            color = glass.navSurface,
            shape = navShape,
            border = BorderStroke(1.dp, glass.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppDimensions.BottomNavHeight)
                    .padding(horizontal = AppDimensions.SpaceXS),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem.entries.forEach { item ->
                    val isSelected = isBottomItemSelected(item, currentRoute)
                    val isScan = item == BottomNavItem.SCAN
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.08f else 1f,
                        animationSpec = tween(180),
                        label = "navIconScale"
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(200),
                        label = "navPillColor"
                    )
                    val tintColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            glass.textMuted
                        },
                        animationSpec = tween(200),
                        label = "navTintColor"
                    )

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
                                    .size(46.dp)
                                    .scale(iconScale)
                                    .shadow(
                                        elevation = 8.dp,
                                        shape = CircleShape,
                                        ambientColor = AppColors.PrimaryPurple.copy(alpha = 0.45f),
                                        spotColor = AppColors.PrimaryPurple.copy(alpha = 0.45f)
                                    )
                                    .clip(CircleShape)
                                    .background(AppColors.PurpleHeroGradient)
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(AppDimensions.IconMD)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(AppDimensions.RadiusPill))
                                    .background(pillColor)
                                    .padding(horizontal = 14.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = tintColor,
                                    modifier = Modifier
                                        .size(AppDimensions.IconMD)
                                        .scale(iconScale)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = AppTypography.LabelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected || isScan) MaterialTheme.colorScheme.primary else glass.textMuted,
                            maxLines = 1
                        )
                    }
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
