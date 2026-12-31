package com.example.mediqo.presentation.expiry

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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediqo.domain.model.AppSettings
import com.example.mediqo.domain.model.ExpiryStatus
import com.example.mediqo.domain.model.MedicineBatch
import com.example.mediqo.domain.repository.ExpiryRepository
import com.example.mediqo.domain.repository.InventoryRepository
import com.example.mediqo.domain.repository.SettingsRepository
import com.example.mediqo.domain.usecase.CalculateExpiryStatusUseCase
import com.example.mediqo.navigation.Routes
import com.example.mediqo.presentation.components.AppCard
import com.example.mediqo.presentation.components.AppDangerButton
import com.example.mediqo.presentation.components.AppDonutChart
import com.example.mediqo.presentation.components.AppEmptyStateCard
import com.example.mediqo.presentation.components.AppErrorBadge
import com.example.mediqo.presentation.components.AppKpiCard
import com.example.mediqo.presentation.components.AppLavenderButton
import com.example.mediqo.presentation.components.AppLavenderCard
import com.example.mediqo.presentation.components.AppLoadingScreen
import com.example.mediqo.presentation.components.AppPrimaryButton
import com.example.mediqo.presentation.components.AppSectionHeader
import com.example.mediqo.presentation.components.AppSuccessBadge
import com.example.mediqo.presentation.components.AppTopBar
import com.example.mediqo.presentation.components.AppWarningBadge
import com.example.mediqo.presentation.components.ChartDataPoint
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
class ExpiryViewModel @Inject constructor(
    private val expiryRepository: ExpiryRepository,
    private val inventoryRepository: InventoryRepository,
    private val settingsRepository: SettingsRepository,
    val expiryUseCase: CalculateExpiryStatusUseCase
) : ViewModel() {

    val allBatches: StateFlow<List<Pair<MedicineBatch, ExpiryStatus>>> =
        expiryRepository.observeAllBatchesWithStatus()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _selectedBatch = MutableStateFlow<MedicineBatch?>(null)
    val selectedBatch = _selectedBatch.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage = _statusMessage.asStateFlow()

    fun upcomingWithin(days: Int) = expiryRepository.observeExpiringWithinDays(days)

    fun loadBatch(batchId: Long) {
        viewModelScope.launch { _selectedBatch.value = inventoryRepository.getBatch(batchId) }
    }

    fun quarantineBatch(batchId: Long, quarantined: Boolean) {
        viewModelScope.launch {
            inventoryRepository.quarantineBatch(batchId, quarantined)
                .onSuccess {
                    _selectedBatch.value = inventoryRepository.getBatch(batchId)
                    _statusMessage.value = if (quarantined) "Batch separated from saleable inventory." else "Batch restored."
                }
        }
    }

    fun runManualScan() {
        viewModelScope.launch {
            val count = expiryRepository.runExpiryScanAndGenerateAlerts()
            _statusMessage.value = "Expiry scan complete. Generated $count new alert(s)."
        }
    }

    fun updateExpiryPreferences(d30: Boolean, d60: Boolean, d90: Boolean, daily: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings {
                it.copy(
                    expiryAlertDays30 = d30,
                    expiryAlertDays60 = d60,
                    expiryAlertDays90 = d90,
                    dailyReminderEnabled = daily
                )
            }
            _statusMessage.value = "Reminder preferences saved."
        }
    }

    fun clearMessage() { _statusMessage.value = null }
}

// SCREEN 21: Expiry Dashboard
@Composable
fun ExpiryDashboardScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: ExpiryViewModel = hiltViewModel()
) {
    val batches by viewModel.allBatches.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()

    val expired = batches.filter { it.second == ExpiryStatus.EXPIRED && it.first.quantity > 0 }
    val near30 = batches.filter { it.second == ExpiryStatus.NEAR_30 && it.first.quantity > 0 }
    val near60 = batches.filter { it.second == ExpiryStatus.NEAR_60 && it.first.quantity > 0 }
    val near90 = batches.filter { it.second == ExpiryStatus.NEAR_90 && it.first.quantity > 0 }
    val safe = batches.filter { it.second == ExpiryStatus.SAFE && it.first.quantity > 0 }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = "ExpiryShield",
            subtitle = "System-date batch expiry monitoring",
            onBackClick = onBack,
            actions = {
                IconButton(onClick = viewModel::runManualScan) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Scan batches", tint = AppColors.Surface)
                }
                IconButton(onClick = { onNavigate(Routes.EXPIRY_SETTINGS) }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Reminder settings", tint = AppColors.Surface)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (statusMsg != null) {
                item {
                    AppLavenderCard(onClick = viewModel::clearMessage) {
                        Text(statusMsg!!, style = AppTypography.BodySmall, color = AppColors.DeepPurple)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppKpiCard("Expired", expired.size.toString(), Icons.Rounded.EventBusy, subtitle = "Isolated", accentColor = AppColors.ErrorRed, accentBg = AppColors.ErrorRedBg, modifier = Modifier.weight(1f), onClick = { onNavigate(Routes.EXPIRY_EXPIRED) })
                    AppKpiCard("≤ 30 Days", near30.size.toString(), Icons.Rounded.Schedule, subtitle = "Urgent", accentColor = AppColors.WarningOrange, accentBg = AppColors.WarningOrangeBg, modifier = Modifier.weight(1f), onClick = { onNavigate(Routes.EXPIRY_UPCOMING) })
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppKpiCard("31–90 Days", (near60.size + near90.size).toString(), Icons.Rounded.NotificationsActive, subtitle = "Monitor", accentColor = AppColors.InfoBlue, accentBg = AppColors.InfoBlueBg, modifier = Modifier.weight(1f), onClick = { onNavigate(Routes.EXPIRY_UPCOMING) })
                    AppKpiCard("Safe Batches", safe.size.toString(), Icons.Rounded.CheckCircle, subtitle = "Saleable", accentColor = AppColors.SuccessGreen, accentBg = AppColors.SuccessGreenBg, modifier = Modifier.weight(1f))
                }
            }
            item {
                AppCard {
                    Text("Batch Expiry Health", style = AppTypography.TitleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(10.dp))
                    AppDonutChart(
                        slices = listOf(
                            ChartDataPoint("Expired", expired.size.toDouble(), AppColors.ErrorRed),
                            ChartDataPoint("Near Expiry", (near30.size + near60.size + near90.size).toDouble(), AppColors.WarningOrange),
                            ChartDataPoint("Safe", safe.size.toDouble(), AppColors.SuccessGreen)
                        ),
                        centerLabel = "Batches",
                        centerValue = batches.size.toString()
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLavenderButton("Expired Batches", onClick = { onNavigate(Routes.EXPIRY_EXPIRED) }, modifier = Modifier.weight(1f))
                    AppLavenderButton("Upcoming Alerts", onClick = { onNavigate(Routes.EXPIRY_UPCOMING) }, modifier = Modifier.weight(1f))
                }
            }
            item { AppSectionHeader("Priority Batches") }
            items((expired + near30).take(6), key = { it.first.id }) { (batch, status) ->
                BatchExpiryCard(batch, status) { onNavigate(Routes.expiryBatch(batch.id)) }
            }
        }
    }
}

// SCREEN 22: Expired Medicine Batches
@Composable
fun ExpiredBatchesScreen(
    onBack: () -> Unit,
    onOpenBatch: (Long) -> Unit,
    viewModel: ExpiryViewModel = hiltViewModel()
) {
    val batches by viewModel.allBatches.collectAsState()
    val expired = batches.filter { it.second == ExpiryStatus.EXPIRED }
    val expiredVal = expired.sumOf { it.first.quantity * it.first.purchasePrice }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Expired Batches", subtitle = "Separated from saleable inventory", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            item {
                AppCard(containerColor = AppColors.ErrorRedBg, borderColor = AppColors.ErrorRed.copy(alpha = 0.35f)) {
                    Text("Total Expired Stock Value", style = AppTypography.LabelSmall, color = AppColors.ErrorRed)
                    Text(FormatUtils.formatCurrency(expiredVal), style = AppTypography.HeadlineLarge, color = AppColors.ErrorRed)
                    Text("${expired.size} batch(es) blocked from billing.", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (expired.isEmpty()) {
                item { AppEmptyStateCard("Zero Expired Batches", "All medicine batches are within valid shelf life.", icon = Icons.Rounded.CheckCircle) }
            } else {
                items(expired, key = { it.first.id }) { (batch, status) ->
                    BatchExpiryCard(batch, status) { onOpenBatch(batch.id) }
                }
            }
        }
    }
}

// SCREEN 23: Upcoming Expiry Alerts (30 / 60 / 90 day monitoring)
@Composable
fun UpcomingExpiryAlertsScreen(
    onBack: () -> Unit,
    onOpenBatch: (Long) -> Unit,
    viewModel: ExpiryViewModel = hiltViewModel()
) {
    var selectedDays by remember { mutableIntStateOf(30) }
    val upcoming by viewModel.upcomingWithin(selectedDays).collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Upcoming Expiry Alerts", subtitle = "30 / 60 / 90-day tracker", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60, 90).forEach { days ->
                        FilterChip(
                            selected = selectedDays == days,
                            onClick = { selectedDays = days },
                            label = { Text("≤ $days Days") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.WarningOrange,
                                selectedLabelColor = AppColors.Surface
                            )
                        )
                    }
                }
            }
            if (upcoming.isEmpty()) {
                item { AppEmptyStateCard("No Expiring Batches", "No active batches expire within $selectedDays days.", icon = Icons.Rounded.CheckCircle) }
            } else {
                items(upcoming, key = { it.first.id }) { (batch, daysLeft) ->
                    AppCard(onClick = { onOpenBatch(batch.id) }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(batch.medicineName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("Batch ${batch.batchNumber} • ${batch.quantity} units", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Expires: ${FormatUtils.formatDate(batch.expiryDate)}", style = AppTypography.LabelSmall, color = AppColors.TextMuted)
                            }
                            if (daysLeft <= 30) AppWarningBadge("$daysLeft d left") else AppSuccessBadge("$daysLeft d left")
                        }
                    }
                }
            }
        }
    }
}

// SCREEN 24: Batch Details
@Composable
fun BatchDetailsScreen(
    batchId: Long,
    onBack: () -> Unit,
    viewModel: ExpiryViewModel = hiltViewModel()
) {
    LaunchedEffect(batchId) { viewModel.loadBatch(batchId) }
    val batch = viewModel.selectedBatch.collectAsState().value ?: run { AppLoadingScreen("Loading batch..."); return }
    val msg by viewModel.statusMessage.collectAsState()
    val status = viewModel.expiryUseCase.classify(batch.expiryDate)
    val days = viewModel.expiryUseCase.daysUntilExpiry(batch.expiryDate)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Batch ${batch.batchNumber}", subtitle = batch.medicineName, onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (msg != null) {
                item { AppLavenderCard(onClick = viewModel::clearMessage) { Text(msg!!, style = AppTypography.BodySmall, color = AppColors.DeepPurple) } }
            }
            item {
                AppCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(batch.medicineName, style = AppTypography.HeadlineMedium, color = AppColors.DeepPurple)
                        when (status) {
                            ExpiryStatus.EXPIRED -> AppErrorBadge("Expired")
                            ExpiryStatus.SAFE -> AppSuccessBadge("Safe")
                            else -> AppWarningBadge("Near Expiry")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    InfoLine("Batch Number", batch.batchNumber)
                    InfoLine("Expiry Date", FormatUtils.formatDate(batch.expiryDate))
                    InfoLine("Days Remaining", if (days < 0) "Expired ${-days} day(s) ago" else "$days day(s)")
                    InfoLine("Available Quantity", "${batch.quantity} units")
                    InfoLine("Purchase Value", FormatUtils.formatCurrency(batch.quantity * batch.purchasePrice))
                    InfoLine("Quarantined", if (batch.isQuarantined) "Yes (Blocked from billing)" else "No")
                }
            }
            item {
                if (batch.isQuarantined) {
                    AppPrimaryButton(text = "Restore to Active Stock", onClick = { viewModel.quarantineBatch(batch.id, false) })
                } else {
                    AppDangerButton(
                        text = "Quarantine from Saleable Stock",
                        icon = Icons.Rounded.Block,
                        onClick = { viewModel.quarantineBatch(batch.id, true) }
                    )
                }
            }
        }
    }
}

// SCREEN 25: Expiry Reminder Settings
@Composable
fun ExpiryReminderSettingsScreen(
    onBack: () -> Unit,
    viewModel: ExpiryViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsState()
    val msg by viewModel.statusMessage.collectAsState()
    var d30 by remember(settings) { mutableStateOf(settings.expiryAlertDays30) }
    var d60 by remember(settings) { mutableStateOf(settings.expiryAlertDays60) }
    var d90 by remember(settings) { mutableStateOf(settings.expiryAlertDays90) }
    var daily by remember(settings) { mutableStateOf(settings.dailyReminderEnabled) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Expiry Reminder Settings", subtitle = "Configure WorkManager alert windows", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (msg != null) {
                item { AppLavenderCard(onClick = viewModel::clearMessage) { Text(msg!!, style = AppTypography.BodySmall, color = AppColors.DeepPurple) } }
            }
            item {
                AppCard {
                    ToggleRow("30-Day Urgent Alerts", "Red/Orange alert for imminent expiry", d30) { d30 = it }
                    ToggleRow("60-Day Warning Alerts", "Monitor stock for discount or return", d60) { d60 = it }
                    ToggleRow("90-Day Advance Alerts", "Early supplier return planning", d90) { d90 = it }
                    ToggleRow("Daily Background Check", "Run ExpiryShield scan every 12 hours", daily) { daily = it }
                }
            }
            item {
                AppPrimaryButton(text = "Save Reminder Preferences", onClick = { viewModel.updateExpiryPreferences(d30, d60, d90, daily) })
            }
        }
    }
}

@Composable
private fun BatchExpiryCard(batch: MedicineBatch, status: ExpiryStatus, onClick: () -> Unit) {
    AppCard(onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(batch.medicineName, style = AppTypography.TitleMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                Text("Batch ${batch.batchNumber} • ${batch.quantity} units", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Exp: ${FormatUtils.formatDate(batch.expiryDate)}", style = AppTypography.LabelSmall, color = AppColors.TextMuted)
            }
            when (status) {
                ExpiryStatus.EXPIRED -> AppErrorBadge("Expired")
                ExpiryStatus.SAFE -> AppSuccessBadge("Safe")
                else -> AppWarningBadge(status.label)
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedThumbColor = AppColors.Surface, checkedTrackColor = AppColors.PrimaryPurple))
    }
}
