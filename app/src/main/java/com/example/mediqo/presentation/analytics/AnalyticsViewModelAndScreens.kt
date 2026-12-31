package com.example.mediqo.presentation.analytics

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediqo.data.util.InvoiceAndReportExporter
import com.example.mediqo.domain.model.AnalyticsSummary
import com.example.mediqo.domain.model.ExportFormat
import com.example.mediqo.domain.model.PharmacyProfile
import com.example.mediqo.domain.repository.AnalyticsRepository
import com.example.mediqo.domain.repository.SettingsRepository
import com.example.mediqo.navigation.Routes
import com.example.mediqo.presentation.components.AppBarChart
import com.example.mediqo.presentation.components.AppCard
import com.example.mediqo.presentation.components.AppDonutChart
import com.example.mediqo.presentation.components.AppGradientHeroCard
import com.example.mediqo.presentation.components.AppHorizontalRatioBar
import com.example.mediqo.presentation.components.AppKpiCard
import com.example.mediqo.presentation.components.AppLavenderBadge
import com.example.mediqo.presentation.components.AppLavenderButton
import com.example.mediqo.presentation.components.AppLavenderCard
import com.example.mediqo.presentation.components.AppLineChart
import com.example.mediqo.presentation.components.AppLoadingScreen
import com.example.mediqo.presentation.components.AppPrimaryButton
import com.example.mediqo.presentation.components.AppSectionHeader
import com.example.mediqo.presentation.components.AppSuccessBadge
import com.example.mediqo.presentation.components.AppTopBar
import com.example.mediqo.presentation.components.ChartDataPoint
import com.example.mediqo.presentation.components.FormatUtils
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    analyticsRepository: AnalyticsRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {
    val summary: StateFlow<AnalyticsSummary?> = analyticsRepository.observeAnalyticsSummary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val profile: StateFlow<PharmacyProfile> = settingsRepository.pharmacyProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PharmacyProfile())
}

// SCREEN 46: Analytics Dashboard
@Composable
fun AnalyticsDashboardScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val data = viewModel.summary.collectAsState().value ?: run { AppLoadingScreen("Calculating analytics..."); return }
    val p = data.profitBreakdown

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "ProfitVision", subtitle = "Revenue, COGS & gross profit analytics", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppGradientHeroCard {
                    Text("Gross Profit (Revenue − COGS)", style = AppTypography.BodySmall, color = AppColors.LightLavender)
                    Text(FormatUtils.formatCurrency(p.grossProfit), style = AppTypography.DisplayLarge, color = AppColors.Surface)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AppLavenderBadge("Margin ${FormatUtils.formatPercent(p.grossMarginPercent)}")
                        AppLavenderBadge("${p.invoiceCount} invoices")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppKpiCard("Total Revenue", FormatUtils.formatCompactCurrency(p.totalRevenue), Icons.Rounded.Payments, modifier = Modifier.weight(1f))
                    AppKpiCard("COGS", FormatUtils.formatCompactCurrency(p.totalCogs), Icons.Rounded.Assessment, accentColor = AppColors.WarningOrange, accentBg = AppColors.WarningOrangeBg, modifier = Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppKpiCard("Avg Invoice", FormatUtils.formatCompactCurrency(p.averageInvoiceValue), Icons.Rounded.Analytics, accentColor = AppColors.InfoBlue, accentBg = AppColors.InfoBlueBg, modifier = Modifier.weight(1f))
                    AppKpiCard("Stock Value", FormatUtils.formatCompactCurrency(p.inventoryValuation), Icons.Rounded.Inventory2, accentColor = AppColors.SuccessGreen, accentBg = AppColors.SuccessGreenBg, modifier = Modifier.weight(1f))
                }
            }
            item {
                AppCard(onClick = { onNavigate(Routes.ANALYTICS_COMPARISON) }) {
                    AppSectionHeader("Category-wise Sales", actionText = "Compare", onActionClick = { onNavigate(Routes.ANALYTICS_COMPARISON) })
                    Spacer(modifier = Modifier.height(10.dp))
                    AppDonutChart(
                        slices = data.categoryBreakdown.take(5).mapIndexed { i, c ->
                            ChartDataPoint(c.category, c.revenue, AppColors.ChartSeries[i % AppColors.ChartSeries.size])
                        },
                        centerLabel = "Revenue",
                        centerValue = FormatUtils.formatCompactCurrency(p.totalRevenue)
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLavenderButton("Sales Compare", onClick = { onNavigate(Routes.ANALYTICS_COMPARISON) }, modifier = Modifier.weight(1f))
                    AppLavenderButton("Top Meds", onClick = { onNavigate(Routes.ANALYTICS_MEDICINES) }, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLavenderButton("COGS Breakdown", onClick = { onNavigate(Routes.ANALYTICS_PROFIT) }, modifier = Modifier.weight(1f))
                    AppLavenderButton("Export Reports", icon = Icons.Rounded.Download, onClick = { onNavigate(Routes.ANALYTICS_EXPORT) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// SCREEN 47: Daily, Weekly and Monthly Sales Comparison
@Composable
fun SalesComparisonScreen(
    onBack: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val data = viewModel.summary.collectAsState().value ?: run { AppLoadingScreen(); return }
    var period by remember { mutableStateOf("Daily") }
    val series = when (period) {
        "Weekly" -> data.weeklySeries
        "Monthly" -> data.monthlySeries
        else -> data.dailySeries
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Sales Comparison", subtitle = "Daily, weekly & monthly trends", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Daily", "Weekly", "Monthly").forEach { label ->
                        FilterChip(
                            selected = period == label,
                            onClick = { period = label },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.PrimaryPurple,
                                selectedLabelColor = AppColors.Surface
                            )
                        )
                    }
                }
            }
            item {
                AppCard {
                    Text("$period Revenue Trend", style = AppTypography.TitleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(10.dp))
                    AppLineChart(series.map { ChartDataPoint(it.label, it.revenue) })
                }
            }
            item {
                AppCard {
                    Text("$period Gross Profit Bars", style = AppTypography.TitleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(10.dp))
                    AppBarChart(series.map { ChartDataPoint(it.label, (it.revenue - it.cogs).coerceAtLeast(0.0), AppColors.SuccessGreen) })
                }
            }
        }
    }
}

// SCREEN 48: Medicine-wise Sales Analysis
@Composable
fun MedicineSalesAnalysisScreen(
    onBack: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val data = viewModel.summary.collectAsState().value ?: run { AppLoadingScreen(); return }
    val maxRev = data.topMedicines.maxOfOrNull { it.revenue }?.coerceAtLeast(1.0) ?: 1.0

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Medicine Sales Analysis", subtitle = "Top-selling items & margins", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            items(data.topMedicines, key = { it.medicineId }) { m ->
                AppCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.medicineName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${m.category} • ${m.unitsSold} units sold", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppSuccessBadge("GP ${FormatUtils.formatCompactCurrency(m.grossProfit)}")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AppHorizontalRatioBar(
                        label = "Revenue ${FormatUtils.formatCurrency(m.revenue)}",
                        valueText = "COGS ${FormatUtils.formatCurrency(m.cogs)}",
                        fraction = (m.revenue / maxRev).toFloat(),
                        color = AppColors.PrimaryPurple
                    )
                }
            }
        }
    }
}

// SCREEN 49: COGS and Gross-Profit Breakdown
@Composable
fun CogsProfitBreakdownScreen(
    onBack: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val data = viewModel.summary.collectAsState().value ?: run { AppLoadingScreen(); return }
    val p = data.profitBreakdown

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "COGS & Gross Profit", subtitle = "Gross Profit = Revenue − COGS", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppCard {
                    ProfitLine("Total Sales Revenue", FormatUtils.formatCurrency(p.totalRevenue), AppColors.DeepPurple)
                    ProfitLine("Cost of Goods Sold (COGS)", FormatUtils.formatCurrency(p.totalCogs), AppColors.WarningOrange)
                    ProfitLine("Gross Profit (Revenue − COGS)", FormatUtils.formatCurrency(p.grossProfit), AppColors.SuccessGreen)
                    ProfitLine("Gross Profit Margin", FormatUtils.formatPercent(p.grossMarginPercent), AppColors.PrimaryPurple)
                    ProfitLine("Invoice Count", p.invoiceCount.toString(), MaterialTheme.colorScheme.onSurface)
                    ProfitLine("Average Invoice Value", FormatUtils.formatCurrency(p.averageInvoiceValue), MaterialTheme.colorScheme.onSurface)
                }
            }
            item {
                AppCard {
                    Text("Inventory & Expiry Exposure", style = AppTypography.TitleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfitLine("Saleable Inventory Valuation", FormatUtils.formatCurrency(p.inventoryValuation), AppColors.SuccessGreen)
                    ProfitLine("Expired Stock Value (At Risk)", FormatUtils.formatCurrency(p.expiredStockValue), AppColors.ErrorRed)
                }
            }
            item {
                AppCard {
                    AppBarChart(
                        listOf(
                            ChartDataPoint("Revenue", p.totalRevenue, AppColors.PrimaryPurple),
                            ChartDataPoint("COGS", p.totalCogs, AppColors.WarningOrange),
                            ChartDataPoint("Gross Profit", p.grossProfit.coerceAtLeast(0.0), AppColors.SuccessGreen)
                        )
                    )
                }
            }
        }
    }
}

// SCREEN 50: Export Reports (PDF, CSV, Excel-compatible .xls)
@Composable
fun ExportReportsScreen(
    onBack: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val data = viewModel.summary.collectAsState().value ?: run { AppLoadingScreen(); return }
    val profile by viewModel.profile.collectAsState()
    var status by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Export Reports", subtitle = "PDF, CSV & Excel-compatible exports", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppLavenderCard {
                    Text("Real Database Reports", style = AppTypography.TitleMedium, color = AppColors.DeepPurple)
                    Text("Exports include revenue, COGS, gross profit, margins, inventory valuation, expiry loss, and top medicines.", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (status != null) {
                item {
                    AppCard(containerColor = AppColors.SuccessGreenBg) {
                        Text(status!!, style = AppTypography.BodySmall, color = AppColors.SuccessGreen)
                    }
                }
            }
            item {
                ExportFormatCard(
                    title = "PDF Executive Report",
                    subtitle = "Formatted summary with ProfitVision formula & top sellers",
                    icon = Icons.Rounded.PictureAsPdf
                ) {
                    InvoiceAndReportExporter.exportAnalyticsReport(context, data, profile, ExportFormat.PDF)
                        .onSuccess { file ->
                            status = "Exported ${file.name}"
                            InvoiceAndReportExporter.shareFile(context, file, ExportFormat.PDF.mimeType, "Share PDF Report")
                        }
                        .onFailure { status = "Export failed: ${it.message}" }
                }
            }
            item {
                ExportFormatCard(
                    title = "CSV Spreadsheet",
                    subtitle = "Comma-separated data ready for analytics tools",
                    icon = Icons.Rounded.TableChart
                ) {
                    InvoiceAndReportExporter.exportAnalyticsReport(context, data, profile, ExportFormat.CSV)
                        .onSuccess { file ->
                            status = "Exported ${file.name}"
                            InvoiceAndReportExporter.shareFile(context, file, ExportFormat.CSV.mimeType, "Share CSV Report")
                        }
                        .onFailure { status = "Export failed: ${it.message}" }
                }
            }
            item {
                ExportFormatCard(
                    title = "Excel Compatible (.xls)",
                    subtitle = "Tab-separated spreadsheet compatible with Microsoft Excel",
                    icon = Icons.Rounded.Download
                ) {
                    InvoiceAndReportExporter.exportAnalyticsReport(context, data, profile, ExportFormat.EXCEL)
                        .onSuccess { file ->
                            status = "Exported ${file.name}"
                            InvoiceAndReportExporter.shareFile(context, file, ExportFormat.EXCEL.mimeType, "Share Excel Report")
                        }
                        .onFailure { status = "Export failed: ${it.message}" }
                }
            }
        }
    }
}

@Composable
private fun ExportFormatCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onExport: () -> Unit
) {
    AppCard {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        AppPrimaryButton(text = "Generate & Share", icon = icon, onClick = onExport)
    }
}

@Composable
private fun ProfitLine(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = AppTypography.BodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = AppTypography.TitleMedium.copy(fontWeight = FontWeight.Bold), color = valueColor)
    }
}
