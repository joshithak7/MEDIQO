package com.example.mediqo.presentation.lowstock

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediqo.domain.model.AlertSeverity
import com.example.mediqo.domain.model.MedicineWithBatches
import com.example.mediqo.domain.model.ReorderSuggestion
import com.example.mediqo.domain.model.StockAlert
import com.example.mediqo.domain.repository.InventoryRepository
import com.example.mediqo.domain.repository.LowStockRepository
import com.example.mediqo.navigation.Routes
import com.example.mediqo.presentation.components.AppCard
import com.example.mediqo.presentation.components.AppConfirmationDialog
import com.example.mediqo.presentation.components.AppEmptyStateCard
import com.example.mediqo.presentation.components.AppErrorBadge
import com.example.mediqo.presentation.components.AppHorizontalRatioBar
import com.example.mediqo.presentation.components.AppKpiCard
import com.example.mediqo.presentation.components.AppLavenderButton
import com.example.mediqo.presentation.components.AppLavenderCard
import com.example.mediqo.presentation.components.AppSectionHeader
import com.example.mediqo.presentation.components.AppSuccessBadge
import com.example.mediqo.presentation.components.AppTextField
import com.example.mediqo.presentation.components.AppTopBar
import com.example.mediqo.presentation.components.AppWarningBadge
import com.example.mediqo.presentation.components.FormatUtils
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LowStockViewModel @Inject constructor(
    private val lowStockRepository: LowStockRepository,
    private val inventoryRepository: InventoryRepository
) : ViewModel() {
    val suggestions: StateFlow<List<ReorderSuggestion>> = lowStockRepository.observeReorderSuggestions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alerts: StateFlow<List<StockAlert>> = lowStockRepository.observeStockAlerts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val medicines: StateFlow<List<MedicineWithBatches>> = inventoryRepository.observeMedicinesWithBatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun runScan() {
        viewModelScope.launch {
            val count = lowStockRepository.runLowStockScanAndGenerateAlerts()
            _message.value = "StockPulse scan complete: $count new alert(s) logged."
        }
    }

    fun updateThreshold(medicineId: Long, newThreshold: Int) {
        viewModelScope.launch {
            inventoryRepository.updateThreshold(medicineId, newThreshold)
                .onSuccess { _message.value = "Minimum threshold updated to $newThreshold." }
        }
    }

    fun resolveAlert(alertId: Long) {
        viewModelScope.launch { lowStockRepository.resolveAlert(alertId) }
    }

    fun clearMessage() { _message.value = null }
}

// SCREEN 26: Low-Stock Dashboard
@Composable
fun LowStockDashboardScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: LowStockViewModel = hiltViewModel()
) {
    val suggestions by viewModel.suggestions.collectAsState()
    val alerts by viewModel.alerts.collectAsState()
    val msg by viewModel.message.collectAsState()
    val critical = suggestions.filter { it.isCritical }
    val estCost = suggestions.sumOf { it.estimatedOrderCost }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = "StockPulse",
            subtitle = "Low-stock intelligence & thresholds",
            onBackClick = onBack,
            actions = {
                IconButton(onClick = viewModel::runScan) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Scan stock", tint = AppColors.Surface)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (msg != null) {
                item { AppLavenderCard(onClick = viewModel::clearMessage) { Text(msg!!, style = AppTypography.BodySmall, color = AppColors.DeepPurple) } }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppKpiCard("Critical", critical.size.toString(), Icons.Rounded.WarningAmber, subtitle = "Urgent", accentColor = AppColors.ErrorRed, accentBg = AppColors.ErrorRedBg, modifier = Modifier.weight(1f), onClick = { onNavigate(Routes.LOWSTOCK_CRITICAL) })
                    AppKpiCard("Reorder Est.", FormatUtils.formatCompactCurrency(estCost), Icons.Rounded.ShoppingCartCheckout, subtitle = "${suggestions.size} items", modifier = Modifier.weight(1f), onClick = { onNavigate(Routes.LOWSTOCK_REORDER) })
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLavenderButton("Thresholds", icon = Icons.Rounded.Tune, onClick = { onNavigate(Routes.LOWSTOCK_THRESHOLDS) }, modifier = Modifier.weight(1f))
                    AppLavenderButton("History", icon = Icons.Rounded.History, onClick = { onNavigate(Routes.LOWSTOCK_HISTORY) }, modifier = Modifier.weight(1f))
                }
            }
            item { AppSectionHeader("Shortage Overview (${suggestions.size})", actionText = "Reorder Plan", onActionClick = { onNavigate(Routes.LOWSTOCK_REORDER) }) }
            if (suggestions.isEmpty()) {
                item { AppEmptyStateCard("Healthy Inventory", "Every active medicine exceeds its minimum threshold.", icon = Icons.Rounded.CheckCircle) }
            } else {
                items(suggestions, key = { it.medicineId }) { s ->
                    AppCard(onClick = { onNavigate(Routes.inventoryDetail(s.medicineId)) }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(s.medicineName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                            if (s.isCritical) AppErrorBadge("Critical") else AppWarningBadge("Low")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        AppHorizontalRatioBar(
                            label = "Supplier: ${s.preferredSupplierName}",
                            valueText = "${s.currentQuantity} / ${s.minThreshold} min",
                            fraction = (s.currentQuantity.toFloat() / s.minThreshold.coerceAtLeast(1)),
                            color = if (s.isCritical) AppColors.ErrorRed else AppColors.WarningOrange
                        )
                    }
                }
            }
            item {
                AppLavenderCard(onClick = { onNavigate(Routes.LOWSTOCK_HISTORY) }) {
                    Text("${alerts.count { !it.isResolved }} active alert(s) logged in history →", style = AppTypography.TitleSmall, color = AppColors.DeepPurple)
                }
            }
        }
    }
}

// SCREEN 27: Critical Stock Alerts
@Composable
fun CriticalStockAlertsScreen(
    onBack: () -> Unit,
    onCreatePurchase: () -> Unit,
    viewModel: LowStockViewModel = hiltViewModel()
) {
    val critical = viewModel.suggestions.collectAsState().value.filter { it.isCritical }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Critical Stock Alerts", subtitle = "${critical.size} urgent shortage(s)", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            if (critical.isEmpty()) {
                item { AppEmptyStateCard("No Critical Shortages", "No medicines are in critical depletion state.", icon = Icons.Rounded.CheckCircle) }
            } else {
                items(critical, key = { it.medicineId }) { item ->
                    AppCard(containerColor = AppColors.ErrorRedBg, borderColor = AppColors.ErrorRed.copy(alpha = 0.35f)) {
                        Text(item.medicineName, style = AppTypography.TitleLarge, color = AppColors.ErrorRed)
                        Text("${item.currentQuantity} left vs ${item.minThreshold} minimum • Supplier: ${item.preferredSupplierName}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.height(8.dp))
                        AppLavenderButton("Prepare Purchase Order", onClick = onCreatePurchase)
                    }
                }
            }
        }
    }
}

// SCREEN 28: Stock Threshold Settings
@Composable
fun StockThresholdSettingsScreen(
    onBack: () -> Unit,
    viewModel: LowStockViewModel = hiltViewModel()
) {
    val medicines by viewModel.medicines.collectAsState()
    val msg by viewModel.message.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = "Stock Threshold Settings", subtitle = "Customize minimum stock levels", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            if (msg != null) {
                item { AppLavenderCard(onClick = viewModel::clearMessage) { Text(msg!!, style = AppTypography.BodySmall, color = AppColors.DeepPurple) } }
            }
            items(medicines, key = { it.medicine.id }) { m ->
                var thresholdText by remember(m.medicine.minStockThreshold) { mutableStateOf(m.medicine.minStockThreshold.toString()) }
                AppCard {
                    Text(m.medicine.name, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("Current saleable: ${m.saleableQuantity} • ${m.medicine.category}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppTextField(thresholdText, { thresholdText = it }, "Min Threshold", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                        AppLavenderButton("Save", onClick = {
                            thresholdText.toIntOrNull()?.let { viewModel.updateThreshold(m.medicine.id, it) }
                        })
                    }
                }
            }
        }
    }
}

// SCREEN 29: Reorder Suggestions (NEVER auto-places orders without confirmation)
@Composable
fun ReorderSuggestionsScreen(
    onBack: () -> Unit,
    onConfirmGoToPurchase: () -> Unit,
    viewModel: LowStockViewModel = hiltViewModel()
) {
    val suggestions by viewModel.suggestions.collectAsState()
    var confirmItem by remember { mutableStateOf<ReorderSuggestion?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Reorder Suggestions", subtitle = "Manual confirmation required", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            item {
                AppLavenderCard {
                    Text("Safety Policy", style = AppTypography.TitleSmall, color = AppColors.DeepPurple)
                    Text("StockPulse never places purchase orders automatically. Confirm below to draft a PO in MediPurchase.", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (suggestions.isEmpty()) {
                item { AppEmptyStateCard("No Reorders Needed", "All stock levels meet your configured thresholds.") }
            } else {
                items(suggestions, key = { it.medicineId }) { s ->
                    AppCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(s.medicineName, style = AppTypography.TitleMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.DeepPurple)
                            if (s.isCritical) AppErrorBadge("Critical") else AppWarningBadge("Reorder")
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("On hand: ${s.currentQuantity} | Min: ${s.minThreshold} | Suggested Qty: ${s.suggestedOrderQuantity}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("Preferred Supplier: ${s.preferredSupplierName} • Est. ${FormatUtils.formatCurrency(s.estimatedOrderCost)}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        AppLavenderButton("Draft Purchase Order", onClick = { confirmItem = s })
                    }
                }
            }
        }
    }

    confirmItem?.let { item ->
        AppConfirmationDialog(
            title = "Proceed to Purchase Entry?",
            message = "Open MediPurchase to manually create a PO for ${item.suggestedOrderQuantity} units of ${item.medicineName} from ${item.preferredSupplierName}?",
            confirmText = "Open MediPurchase",
            onConfirm = {
                confirmItem = null
                onConfirmGoToPurchase()
            },
            onDismiss = { confirmItem = null }
        )
    }
}

// SCREEN 30: Alert History
@Composable
fun AlertHistoryScreen(
    onBack: () -> Unit,
    viewModel: LowStockViewModel = hiltViewModel()
) {
    val alerts by viewModel.alerts.collectAsState()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Alert History", subtitle = "${alerts.size} recorded alerts", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            if (alerts.isEmpty()) {
                item { AppEmptyStateCard("No Alerts Logged", "Run a scan from StockPulse or ExpiryShield to record alerts.") }
            } else {
                items(alerts, key = { it.id }) { alert ->
                    AppCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(alert.medicineName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            when {
                                alert.isResolved -> AppSuccessBadge("Resolved")
                                alert.severity == AlertSeverity.CRITICAL || alert.severity == AlertSeverity.EXPIRY_URGENT -> AppErrorBadge(alert.severity.label)
                                else -> AppWarningBadge(alert.severity.label)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(alert.message, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(FormatUtils.formatTimestamp(alert.createdAt), style = AppTypography.LabelSmall, color = AppColors.TextMuted)
                        if (!alert.isResolved) {
                            Spacer(modifier = Modifier.height(8.dp))
                            AppLavenderButton("Mark Resolved", onClick = { viewModel.resolveAlert(alert.id) })
                        }
                    }
                }
            }
        }
    }
}
