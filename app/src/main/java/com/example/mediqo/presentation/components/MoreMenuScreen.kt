package com.example.mediqo.presentation.components

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.mediqo.navigation.Routes
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography

private data class ModuleNavTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val bg: Color,
    val route: String
)

@Composable
fun MoreMenuScreen(
    onNavigate: (String) -> Unit,
    onSignOut: () -> Unit,
    innerPadding: PaddingValues = PaddingValues(0.dp)
) {
    var showSignOutDialog by remember { mutableStateOf(false) }

    val modules = remember {
        listOf(
            ModuleNavTile(
                title = "ExpiryShield",
                subtitle = "Expired & 30/60/90-day batch monitor",
                icon = Icons.Rounded.EventBusy,
                color = AppColors.ErrorRed,
                bg = AppColors.ErrorRedBg,
                route = Routes.EXPIRY_DASHBOARD
            ),
            ModuleNavTile(
                title = "StockPulse",
                subtitle = "Low-stock alerts, thresholds & reorder suggestions",
                icon = Icons.Rounded.WarningAmber,
                color = AppColors.WarningOrange,
                bg = AppColors.WarningOrangeBg,
                route = Routes.LOWSTOCK_DASHBOARD
            ),
            ModuleNavTile(
                title = "SupplierConnect",
                subtitle = "Directory, profiles & supplier purchase history",
                icon = Icons.Rounded.LocalShipping,
                color = AppColors.InfoBlue,
                bg = AppColors.InfoBlueBg,
                route = Routes.SUPPLIER_DIRECTORY
            ),
            ModuleNavTile(
                title = "MediPurchase",
                subtitle = "Purchase orders, batch entry & invoices",
                icon = Icons.Rounded.ShoppingBag,
                color = AppColors.PrimaryPurple,
                bg = AppColors.LightLavender,
                route = Routes.PURCHASE_DASHBOARD
            ),
            ModuleNavTile(
                title = "ProfitVision",
                subtitle = "Sales comparison, COGS, gross profit & exports",
                icon = Icons.Rounded.Analytics,
                color = AppColors.SuccessGreen,
                bg = AppColors.SuccessGreenBg,
                route = Routes.ANALYTICS_DASHBOARD
            ),
            ModuleNavTile(
                title = "Workspace Settings",
                subtitle = "Pharmacy profile, team, security & API config",
                icon = Icons.Rounded.Settings,
                color = AppColors.DeepPurple,
                bg = AppColors.SoftLavender,
                route = Routes.SETTINGS_HUB
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(
            title = "MEDIQO Modules",
            subtitle = "All intelligent pharmacy operations"
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AppDimensions.ScreenPadding,
                end = AppDimensions.ScreenPadding,
                top = AppDimensions.SpaceMD,
                bottom = innerPadding.calculateBottomPadding() + AppDimensions.SpaceLG
            ),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            item {
                AppLavenderCard {
                    Text(
                        text = "Quick Operations Suite",
                        style = AppTypography.TitleMedium,
                        color = AppColors.DeepPurple
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Access expiry tracking, reorder intelligence, suppliers, purchases, analytics, and pharmacy settings.",
                        style = AppTypography.BodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(modules.size) { idx ->
                val item = modules[idx]
                AppCard(onClick = { onNavigate(item.route) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(AppDimensions.RadiusMD))
                                .background(item.bg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.color,
                                modifier = Modifier.size(AppDimensions.IconMD)
                            )
                        }
                        Spacer(modifier = Modifier.width(AppDimensions.SpaceMD))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = AppTypography.TitleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.subtitle,
                                style = AppTypography.BodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open ${item.title}",
                            tint = AppColors.TextMuted
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(AppDimensions.SpaceXS))
                AppDangerButton(
                    text = "Sign Out",
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    outlined = true,
                    onClick = { showSignOutDialog = true }
                )
            }
        }
    }

    if (showSignOutDialog) {
        AppConfirmationDialog(
            title = "Sign Out of MEDIQO?",
            message = "Your encrypted session token will be cleared from this device. Local pharmacy data stays safely stored.",
            confirmText = "Sign Out",
            isDestructive = true,
            onConfirm = {
                showSignOutDialog = false
                onSignOut()
            },
            onDismiss = { showSignOutDialog = false }
        )
    }
}
