package com.example.mediqo.presentation.dashboard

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.mediqo.domain.model.ExpiryStatus
import com.example.mediqo.domain.model.NotificationType
import com.example.mediqo.navigation.Routes
import com.example.mediqo.presentation.components.AppBarChart
import com.example.mediqo.presentation.components.AppCard
import com.example.mediqo.presentation.components.AppDonutChart
import com.example.mediqo.presentation.components.AppEmptyStateCard
import com.example.mediqo.presentation.components.AppErrorBadge
import com.example.mediqo.presentation.components.AppGradientHeroCard
import com.example.mediqo.presentation.components.AppInfoBadge
import com.example.mediqo.presentation.components.AppKpiCard
import com.example.mediqo.presentation.components.AppLavenderBadge
import com.example.mediqo.presentation.components.AppLavenderButton
import com.example.mediqo.presentation.components.AppLineChart
import com.example.mediqo.presentation.components.AppLoadingScreen
import com.example.mediqo.presentation.components.AppSectionHeader
import com.example.mediqo.presentation.components.AppSuccessBadge
import com.example.mediqo.presentation.components.AppTextActionButton
import com.example.mediqo.presentation.components.AppTopBar
import com.example.mediqo.presentation.components.AppWarningBadge
import com.example.mediqo.presentation.components.ChartDataPoint
import com.example.mediqo.presentation.components.FormatUtils
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography

// SCREEN 6: Main Dashboard
@Composable
fun MainDashboardScreen(
    onNavigate: (String) -> Unit,
    innerPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val summary = state.summary

    if (state.isLoading || summary == null) {
        AppLoadingScreen("Loading pharmacy metrics...")
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(
            title = state.pharmacyName,
            subtitle = "MediDashboard • Live Room Metrics",
            actions = {
                IconButton(onClick = { onNavigate(Routes.DASHBOARD_NOTIFICATIONS) }) {
                    BadgedBox(
                        badge = {
                            if (summary.unreadNotifications > 0) {
                                Badge(containerColor = AppColors.ErrorRed) {
                                    Text(summary.unreadNotifications.toString(), color = AppColors.Surface)
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = AppColors.Surface)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AppDimensions.ScreenPadding,
                end = AppDimensions.ScreenPadding,
                top = AppDimensions.SpaceMD,
                bottom = innerPadding.calculateBottomPadding() + AppDimensions.SpaceLG
            ),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppGradientHeroCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Today's Sales", style = AppTypography.BodySmall, color = AppColors.LightLavender)
                            Text(
                                FormatUtils.formatCurrency(summary.todaySales, state.currencySymbol),
                                style = AppTypography.DisplayLarge,
                                color = AppColors.Surface
                            )
                        }
                        AppLavenderBadge("${summary.todayInvoices} bills")
                    }
                    Spacer(modifier = Modifier.height(AppDimensions.SpaceMD))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Weekly Revenue", style = AppTypography.LabelSmall, color = AppColors.LightLavender)
                            Text(
                                FormatUtils.formatCompactCurrency(summary.weeklyRevenue, state.currencySymbol),
                                style = AppTypography.TitleLarge,
                                color = AppColors.Surface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Monthly Revenue", style = AppTypography.LabelSmall, color = AppColors.LightLavender)
                            Text(
                                FormatUtils.formatCompactCurrency(summary.monthlyRevenue, state.currencySymbol),
                                style = AppTypography.TitleLarge,
                                color = AppColors.Surface
                            )
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppKpiCard(
                        title = "Active Medicines",
                        value = summary.activeMedicines.toString(),
                        subtitle = "StockSync",
                        icon = Icons.Rounded.Medication,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.DASHBOARD_INVENTORY) }
                    )
                    AppKpiCard(
                        title = "Inventory Value",
                        value = FormatUtils.formatCompactCurrency(summary.totalInventoryValue, state.currencySymbol),
                        subtitle = "Saleable",
                        icon = Icons.Rounded.Inventory2,
                        accentColor = AppColors.SuccessGreen,
                        accentBg = AppColors.SuccessGreenBg,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.DASHBOARD_INVENTORY) }
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppKpiCard(
                        title = "Low-Stock Items",
                        value = summary.lowStockCount.toString(),
                        subtitle = "${summary.criticalStockCount} critical",
                        icon = Icons.Rounded.WarningAmber,
                        accentColor = AppColors.WarningOrange,
                        accentBg = AppColors.WarningOrangeBg,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.LOWSTOCK_DASHBOARD) }
                    )
                    AppKpiCard(
                        title = "Expiring Batches",
                        value = (summary.expiredBatchCount + summary.expiringSoonCount).toString(),
                        subtitle = "${summary.expiredBatchCount} expired",
                        icon = Icons.Rounded.EventBusy,
                        accentColor = AppColors.ErrorRed,
                        accentBg = AppColors.ErrorRedBg,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.EXPIRY_DASHBOARD) }
                    )
                }
            }

            item {
                AppSectionHeader("Quick Actions")
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLavenderButton(
                        text = "Scan Rx",
                        icon = Icons.Rounded.DocumentScanner,
                        onClick = { onNavigate(Routes.RX_CAMERA) },
                        modifier = Modifier.weight(1f)
                    )
                    AppLavenderButton(
                        text = "New Bill",
                        icon = Icons.Rounded.Receipt,
                        onClick = { onNavigate(Routes.BILLING_CREATE) },
                        modifier = Modifier.weight(1f)
                    )
                    AppLavenderButton(
                        text = "Purchase",
                        icon = Icons.Rounded.AddShoppingCart,
                        onClick = { onNavigate(Routes.PURCHASE_NEW) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                AppCard(onClick = { onNavigate(Routes.DASHBOARD_SALES) }) {
                    AppSectionHeader("7-Day Sales Trend", actionText = "Details", onActionClick = { onNavigate(Routes.DASHBOARD_SALES) })
                    Spacer(modifier = Modifier.height(10.dp))
                    AppLineChart(
                        dataPoints = summary.weeklySalesTrend.map { ChartDataPoint(it.label, it.revenue) }
                    )
                }
            }

            item {
                AppSectionHeader(
                    title = "Recent Transactions",
                    actionText = "View All",
                    onActionClick = { onNavigate(Routes.DASHBOARD_TRANSACTIONS) }
                )
            }

            items(summary.recentSales.take(4), key = { it.id }) { sale ->
                AppCard(onClick = { onNavigate(Routes.billingGenerated(sale.id)) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sale.customerName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${sale.invoiceNumber} • ${FormatUtils.formatDate(sale.saleDate)}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(FormatUtils.formatCurrency(sale.totalAmount), style = AppTypography.TitleMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.DeepPurple)
                            AppLavenderBadge(sale.paymentMethod.label)
                        }
                    }
                }
            }

            item {
                AppSectionHeader("Recent Purchases", actionText = "History", onActionClick = { onNavigate(Routes.PURCHASE_HISTORY) })
            }
            items(summary.recentPurchases.take(3), key = { "p-${it.id}" }) { po ->
                AppCard(onClick = { onNavigate(Routes.purchaseInvoice(po.id)) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(po.supplierName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${po.invoiceNumber} • ${FormatUtils.formatDate(po.purchaseDate)}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(FormatUtils.formatCurrency(po.totalAmount), style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurface)
                            AppSuccessBadge(po.status.label)
                        }
                    }
                }
            }
        }
    }
}

// SCREEN 7: Sales Overview
@Composable
fun SalesOverviewScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val summary = state.summary ?: run { AppLoadingScreen(); return }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Sales Overview", subtitle = "Revenue & daily invoice performance", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppKpiCard("Today", FormatUtils.formatCompactCurrency(summary.todaySales), Icons.Rounded.TrendingUp, modifier = Modifier.weight(1f))
                    AppKpiCard("This Week", FormatUtils.formatCompactCurrency(summary.weeklyRevenue), Icons.Rounded.Analytics, accentColor = AppColors.SuccessGreen, accentBg = AppColors.SuccessGreenBg, modifier = Modifier.weight(1f))
                }
            }
            item {
                AppCard {
                    Text("Daily Revenue Bars", style = AppTypography.TitleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(10.dp))
                    AppBarChart(dataPoints = summary.weeklySalesTrend.map { ChartDataPoint(it.label, it.revenue) })
                }
            }
            item {
                AppCard(onClick = { onNavigate(Routes.ANALYTICS_DASHBOARD) }) {
                    Text("Open Full ProfitVision Analytics →", style = AppTypography.TitleMedium, color = AppColors.PrimaryPurple)
                    Text("View COGS, Gross Profit (Revenue − COGS), margins, and export PDF/CSV reports.", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// SCREEN 8: Inventory Summary
@Composable
fun InventorySummaryScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val safeCount = state.medicines.count { it.expiryStatus == ExpiryStatus.SAFE && !it.isLowStock }
    val lowCount = state.medicines.count { it.isLowStock }
    val expCount = state.medicines.count { it.expiredQuantity > 0 }
    val nearCount = state.medicines.count { it.expiryStatus in listOf(ExpiryStatus.NEAR_30, ExpiryStatus.NEAR_60, ExpiryStatus.NEAR_90) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Inventory Summary", subtitle = "Live batch & stock distribution", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppCard {
                    Text("Health Breakdown", style = AppTypography.TitleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(12.dp))
                    AppDonutChart(
                        slices = listOf(
                            ChartDataPoint("Healthy", safeCount.toDouble(), AppColors.SuccessGreen),
                            ChartDataPoint("Low Stock", lowCount.toDouble(), AppColors.WarningOrange),
                            ChartDataPoint("Near Expiry", nearCount.toDouble(), AppColors.InfoBlue),
                            ChartDataPoint("Expired", expCount.toDouble(), AppColors.ErrorRed)
                        ),
                        centerLabel = "Medicines",
                        centerValue = state.medicines.size.toString()
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppLavenderButton("Manage Stock", onClick = { onNavigate(Routes.INVENTORY_OVERVIEW) }, modifier = Modifier.weight(1f))
                    AppLavenderButton("Expiry Shield", onClick = { onNavigate(Routes.EXPIRY_DASHBOARD) }, modifier = Modifier.weight(1f))
                }
            }
            items(state.medicines, key = { it.medicine.id }) { item ->
                AppCard(onClick = { onNavigate(Routes.inventoryDetail(item.medicine.id)) }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.medicine.name, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${item.medicine.category} • ${item.batches.size} batch(es)", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        when {
                            item.isCriticalStock -> AppErrorBadge("${item.saleableQuantity} left")
                            item.isLowStock -> AppWarningBadge("${item.saleableQuantity} left")
                            else -> AppSuccessBadge("${item.saleableQuantity} qty")
                        }
                    }
                }
            }
        }
    }
}

// SCREEN 9: Recent Transactions
@Composable
fun RecentTransactionsScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Recent Transactions", subtitle = "${state.allSales.size} recorded sales", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            if (state.allSales.isEmpty()) {
                item {
                    AppEmptyStateCard("No Transactions", "Create your first bill in QuickBill to record sales.")
                }
            } else {
                items(state.allSales, key = { it.id }) { sale ->
                    AppCard(onClick = { onNavigate(Routes.billingGenerated(sale.id)) }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sale.customerName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${sale.invoiceNumber} • ${FormatUtils.formatDate(sale.saleDate)}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(FormatUtils.formatCurrency(sale.totalAmount), style = AppTypography.TitleMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.DeepPurple)
                                AppInfoBadge(sale.paymentMethod.label)
                            }
                        }
                    }
                }
            }
        }
    }
}

// SCREEN 10: Notifications
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = "Notifications",
            subtitle = "${state.notifications.count { !it.isRead }} unread",
            onBackClick = onBack,
            actions = {
                IconButton(onClick = viewModel::markAllNotificationsRead) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = "Mark all read", tint = AppColors.Surface)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            if (state.notifications.any { it.isRead }) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        AppTextActionButton("Clear Read", onClick = viewModel::clearReadNotifications)
                    }
                }
            }
            if (state.notifications.isEmpty()) {
                item {
                    AppEmptyStateCard("All Caught Up", "No active alerts or notifications right now.", icon = Icons.Rounded.Notifications)
                }
            } else {
                items(state.notifications, key = { it.id }) { notif ->
                    AppCard(
                        containerColor = if (notif.isRead) AppColors.Surface else AppColors.SoftLavender,
                        onClick = {
                            viewModel.markNotificationRead(notif.id)
                            if (notif.targetRoute.isNotBlank()) onNavigate(notif.targetRoute)
                        }
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            notif.isRead -> AppColors.Border
                                            notif.type == NotificationType.EXPIRY -> AppColors.ErrorRed
                                            notif.type == NotificationType.LOW_STOCK -> AppColors.WarningOrange
                                            else -> AppColors.PrimaryPurple
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(notif.title, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(notif.message, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(FormatUtils.formatTimestamp(notif.createdAt), style = AppTypography.LabelSmall, color = AppColors.TextMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
