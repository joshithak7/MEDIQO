package com.example.mediqo.presentation.purchase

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediqo.domain.model.Medicine
import com.example.mediqo.domain.model.Purchase
import com.example.mediqo.domain.model.PurchaseItem
import com.example.mediqo.domain.model.PurchaseStatus
import com.example.mediqo.domain.model.PurchaseWithItems
import com.example.mediqo.domain.model.Supplier
import com.example.mediqo.domain.repository.InventoryRepository
import com.example.mediqo.domain.repository.PurchaseRepository
import com.example.mediqo.domain.repository.SupplierRepository
import com.example.mediqo.navigation.Routes
import com.example.mediqo.presentation.components.AppCard
import com.example.mediqo.presentation.components.AppDangerButton
import com.example.mediqo.presentation.components.AppDatePickerField
import com.example.mediqo.presentation.components.AppDropdownField
import com.example.mediqo.presentation.components.AppEmptyStateCard
import com.example.mediqo.presentation.components.AppErrorBadge
import com.example.mediqo.presentation.components.AppErrorStateCard
import com.example.mediqo.presentation.components.AppKpiCard
import com.example.mediqo.presentation.components.AppLavenderButton
import com.example.mediqo.presentation.components.AppLavenderCard
import com.example.mediqo.presentation.components.AppLoadingScreen
import com.example.mediqo.presentation.components.AppPrimaryButton
import com.example.mediqo.presentation.components.AppSecondaryButton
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class PurchaseDraftState(
    val selectedSupplierId: Long? = null,
    val purchaseDate: String = LocalDate.now().toString(),
    val taxPercentText: String = "12",
    val discountText: String = "0",
    val notes: String = "",
    val draftItems: List<PurchaseItem> = emptyList(),
    val error: String? = null,
    val isSaving: Boolean = false
) {
    val subtotal: Double get() = draftItems.sumOf { it.lineTotal }
    val taxAmount: Double get() = (subtotal - (discountText.toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0) * ((taxPercentText.toDoubleOrNull() ?: 0.0) / 100.0)
    val grandTotal: Double get() = (subtotal - (discountText.toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0) + taxAmount
}

@HiltViewModel
class PurchaseViewModel @Inject constructor(
    private val purchaseRepository: PurchaseRepository,
    supplierRepository: SupplierRepository,
    inventoryRepository: InventoryRepository
) : ViewModel() {

    val purchases: StateFlow<List<Purchase>> = purchaseRepository.observePurchases()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suppliers: StateFlow<List<Supplier>> = supplierRepository.observeSuppliers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val medicines: StateFlow<List<Medicine>> = inventoryRepository.observeMedicinesWithBatches()
        .map { list -> list.map { it.medicine } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _draft = MutableStateFlow(PurchaseDraftState())
    val draft = _draft.asStateFlow()

    private val _invoice = MutableStateFlow<PurchaseWithItems?>(null)
    val invoice = _invoice.asStateFlow()

    private val _createdPurchaseId = MutableSharedFlow<Long>()
    val createdPurchaseId = _createdPurchaseId.asSharedFlow()

    fun updateDraft(transform: (PurchaseDraftState) -> PurchaseDraftState) = _draft.update { transform(it).copy(error = null) }

    fun addItem(item: PurchaseItem) {
        _draft.update { it.copy(draftItems = it.draftItems + item, error = null) }
    }

    fun removeItem(index: Int) {
        _draft.update { it.copy(draftItems = it.draftItems.filterIndexed { i, _ -> i != index }) }
    }

    fun submitPurchase(confirmImmediately: Boolean) {
        val d = _draft.value
        val supplierId = d.selectedSupplierId
        if (supplierId == null) {
            _draft.update { it.copy(error = "Please select a registered supplier.") }
            return
        }
        if (d.draftItems.isEmpty()) {
            _draft.update { it.copy(error = "Add at least one medicine & batch item.") }
            return
        }
        viewModelScope.launch {
            _draft.update { it.copy(isSaving = true, error = null) }
            purchaseRepository.createAndConfirmPurchase(
                supplierId = supplierId,
                purchaseDate = d.purchaseDate,
                items = d.draftItems,
                taxPercent = d.taxPercentText.toDoubleOrNull() ?: 12.0,
                discountAmount = d.discountText.toDoubleOrNull() ?: 0.0,
                notes = d.notes,
                confirmImmediately = confirmImmediately
            ).onSuccess { id ->
                _draft.value = PurchaseDraftState()
                _createdPurchaseId.emit(id)
            }.onFailure { err ->
                _draft.update { it.copy(isSaving = false, error = err.message ?: "Could not save purchase") }
            }
        }
    }

    fun loadInvoice(id: Long) {
        viewModelScope.launch { _invoice.value = purchaseRepository.getPurchaseWithItems(id) }
    }

    fun confirmDraft(id: Long) {
        viewModelScope.launch {
            purchaseRepository.confirmDraftPurchase(id).onSuccess { loadInvoice(id) }
        }
    }

    fun cancelDraft(id: Long) {
        viewModelScope.launch {
            purchaseRepository.cancelPurchase(id).onSuccess { loadInvoice(id) }
        }
    }
}

// SCREEN 36: Purchase Dashboard
@Composable
fun PurchaseDashboardScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: PurchaseViewModel
) {
    val purchases by viewModel.purchases.collectAsState()
    val totalSpend = purchases.filter { it.status == PurchaseStatus.CONFIRMED }.sumOf { it.totalAmount }
    val drafts = purchases.count { it.status == PurchaseStatus.DRAFT }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = "MediPurchase",
            subtitle = "Procurement & transactional stock receipts",
            onBackClick = onBack,
            actions = {
                IconButton(onClick = { onNavigate(Routes.PURCHASE_HISTORY) }) {
                    Icon(Icons.Rounded.History, contentDescription = "History", tint = AppColors.Surface)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppKpiCard("Confirmed Spend", FormatUtils.formatCompactCurrency(totalSpend), Icons.Rounded.ShoppingBag, modifier = Modifier.weight(1f))
                    AppKpiCard("Pending Drafts", drafts.toString(), Icons.Rounded.AddShoppingCart, accentColor = AppColors.WarningOrange, accentBg = AppColors.WarningOrangeBg, modifier = Modifier.weight(1f))
                }
            }
            item {
                AppPrimaryButton(
                    text = "Create New Purchase Entry",
                    icon = Icons.Rounded.Add,
                    onClick = { onNavigate(Routes.PURCHASE_NEW) }
                )
            }
            item { AppSectionHeader("Recent Purchase Orders", actionText = "View All", onActionClick = { onNavigate(Routes.PURCHASE_HISTORY) }) }
            if (purchases.isEmpty()) {
                item { AppEmptyStateCard("No Purchases Yet", "Record supplier purchases to update batch inventory atomically.") }
            } else {
                items(purchases.take(6), key = { it.id }) { po ->
                    PurchaseSummaryCard(po) { onNavigate(Routes.purchaseInvoice(po.id)) }
                }
            }
        }
    }
}

// SCREEN 37: New Purchase Entry
@Composable
fun NewPurchaseEntryScreen(
    onBack: () -> Unit,
    onAddItems: () -> Unit,
    onCreatedInvoice: (Long) -> Unit,
    viewModel: PurchaseViewModel
) {
    val d by viewModel.draft.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.createdPurchaseId.collect { id -> onCreatedInvoice(id) }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = "New Purchase Entry", subtitle = "Inventory updates only on confirmation", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (d.error != null) item { AppErrorStateCard(d.error!!) }
            item {
                AppCard {
                    AppDropdownField(
                        label = "Select Registered Supplier",
                        selectedItem = suppliers.firstOrNull { it.id == d.selectedSupplierId },
                        items = suppliers.filter { it.isActive },
                        itemLabel = { "${it.businessName} (${it.city})" },
                        onItemSelected = { sup -> viewModel.updateDraft { it.copy(selectedSupplierId = sup.id) } }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AppDatePickerField("Purchase Date", d.purchaseDate, { dt -> viewModel.updateDraft { it.copy(purchaseDate = dt) } })
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(d.taxPercentText, { v -> viewModel.updateDraft { it.copy(taxPercentText = v) } }, "GST %", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        AppTextField(d.discountText, { v -> viewModel.updateDraft { it.copy(discountText = v) } }, "Discount (₹)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(d.notes, { v -> viewModel.updateDraft { it.copy(notes = v) } }, "Notes / Reference")
                }
            }
            item {
                AppSectionHeader("Purchase Items (${d.draftItems.size})", actionText = "+ Add Medicine", onActionClick = onAddItems)
            }
            if (d.draftItems.isEmpty()) {
                item {
                    AppLavenderCard(onClick = onAddItems) {
                        Text("Tap to add medicines, batches & expiry dates →", style = AppTypography.TitleSmall, color = AppColors.DeepPurple)
                    }
                }
            } else {
                items(d.draftItems.size) { idx ->
                    val item = d.draftItems[idx]
                    AppCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.medicineName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("Batch ${item.batchNumber} • Exp ${item.expiryDate}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${item.quantity} × ${FormatUtils.formatCurrency(item.unitCost)} = ${FormatUtils.formatCurrency(item.lineTotal)}", style = AppTypography.LabelMedium, color = AppColors.DeepPurple)
                            }
                            IconButton(onClick = { viewModel.removeItem(idx) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove item", tint = AppColors.ErrorRed)
                            }
                        }
                    }
                }
            }
            item {
                AppCard {
                    PurchaseTotalLine("Subtotal", FormatUtils.formatCurrency(d.subtotal))
                    PurchaseTotalLine("Tax", FormatUtils.formatCurrency(d.taxAmount))
                    PurchaseTotalLine("Discount", "-${FormatUtils.formatCurrency(d.discountText.toDoubleOrNull() ?: 0.0)}")
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Grand Total", style = AppTypography.TitleLarge, color = AppColors.DeepPurple)
                        Text(FormatUtils.formatCurrency(d.grandTotal), style = AppTypography.TitleLarge.copy(fontWeight = FontWeight.Bold), color = AppColors.PrimaryPurple)
                    }
                }
            }
            item {
                AppPrimaryButton(text = "Confirm Receipt & Update Stock", isLoading = d.isSaving, onClick = { viewModel.submitPurchase(confirmImmediately = true) })
                Spacer(modifier = Modifier.height(8.dp))
                AppSecondaryButton(text = "Save as Draft (No Stock Update)", enabled = !d.isSaving, onClick = { viewModel.submitPurchase(confirmImmediately = false) })
            }
        }
    }
}

// SCREEN 38: Add Medicines and Batch Details
@Composable
fun AddPurchaseItemsScreen(
    onBack: () -> Unit,
    viewModel: PurchaseViewModel
) {
    val medicines by viewModel.medicines.collectAsState()
    var selectedMed by remember { mutableStateOf<Medicine?>(null) }
    var batchNo by remember { mutableStateOf("") }
    var expiry by remember { mutableStateOf(LocalDate.now().plusMonths(12).toString()) }
    var qtyText by remember { mutableStateOf("20") }
    var unitCost by remember { mutableStateOf("") }
    var sellPrice by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = "Add Medicine & Batch", subtitle = "Include expiry date & pricing", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (err != null) item { AppErrorStateCard(err!!) }
            item {
                AppCard {
                    AppDropdownField(
                        label = "Select Medicine",
                        selectedItem = selectedMed,
                        items = medicines,
                        itemLabel = { "${it.name} (${it.category})" },
                        onItemSelected = { med ->
                            selectedMed = med
                            unitCost = med.purchasePrice.toString()
                            sellPrice = med.sellingPrice.toString()
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(batchNo, { batchNo = it }, "Batch Number (e.g. PCM-26Z)")
                    Spacer(modifier = Modifier.height(10.dp))
                    AppDatePickerField("Expiry Date", expiry, { expiry = it })
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(qtyText, { qtyText = it }, "Quantity", keyboardType = KeyboardType.Number)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(unitCost, { unitCost = it }, "Unit Cost", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        AppTextField(sellPrice, { sellPrice = it }, "Selling Price", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    AppPrimaryButton(text = "Add to Purchase Order", onClick = {
                        val med = selectedMed
                        val qty = qtyText.toIntOrNull() ?: 0
                        val cost = unitCost.toDoubleOrNull() ?: 0.0
                        val sell = sellPrice.toDoubleOrNull() ?: 0.0
                        when {
                            med == null -> err = "Select a medicine"
                            batchNo.isBlank() -> err = "Enter batch number"
                            qty <= 0 -> err = "Quantity must be greater than 0"
                            cost <= 0 || sell <= 0 -> err = "Enter valid unit cost and selling price"
                            else -> {
                                viewModel.addItem(
                                    PurchaseItem(
                                        medicineId = med.id,
                                        medicineName = med.name,
                                        batchNumber = batchNo.trim().uppercase(),
                                        expiryDate = expiry,
                                        quantity = qty,
                                        unitCost = cost,
                                        sellingPrice = sell
                                    )
                                )
                                onBack()
                            }
                        }
                    })
                }
            }
        }
    }
}

// SCREEN 39: Purchase Invoice
@Composable
fun PurchaseInvoiceScreen(
    purchaseId: Long,
    onBack: () -> Unit,
    viewModel: PurchaseViewModel
) {
    LaunchedEffect(purchaseId) { viewModel.loadInvoice(purchaseId) }
    val inv = viewModel.invoice.collectAsState().value ?: run { AppLoadingScreen("Loading invoice..."); return }
    val po = inv.purchase

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = po.invoiceNumber, subtitle = po.supplierName, onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppLavenderCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(po.supplierName, style = AppTypography.HeadlineMedium, color = AppColors.DeepPurple)
                            Text("Date: ${FormatUtils.formatDate(po.purchaseDate)}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        when (po.status) {
                            PurchaseStatus.CONFIRMED -> AppSuccessBadge("Confirmed")
                            PurchaseStatus.DRAFT -> AppWarningBadge("Draft")
                            PurchaseStatus.CANCELLED -> AppErrorBadge("Cancelled")
                        }
                    }
                }
            }
            items(inv.items, key = { it.id }) { item ->
                AppCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.medicineName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Batch ${item.batchNumber} • Exp ${FormatUtils.formatDate(item.expiryDate)}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${item.quantity} × ${FormatUtils.formatCurrency(item.unitCost)}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatCurrency(item.lineTotal), style = AppTypography.TitleSmall, color = AppColors.DeepPurple)
                        }
                    }
                }
            }
            item {
                AppCard {
                    PurchaseTotalLine("Subtotal", FormatUtils.formatCurrency(po.subtotal))
                    PurchaseTotalLine("Tax", FormatUtils.formatCurrency(po.taxAmount))
                    PurchaseTotalLine("Discount", "-${FormatUtils.formatCurrency(po.discountAmount)}")
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Amount", style = AppTypography.TitleLarge, color = AppColors.DeepPurple)
                        Text(FormatUtils.formatCurrency(po.totalAmount), style = AppTypography.TitleLarge.copy(fontWeight = FontWeight.Bold), color = AppColors.PrimaryPurple)
                    }
                }
            }
            if (po.status == PurchaseStatus.DRAFT) {
                item {
                    AppPrimaryButton(text = "Confirm Receipt & Update Inventory", onClick = { viewModel.confirmDraft(po.id) })
                    Spacer(modifier = Modifier.height(8.dp))
                    AppDangerButton(text = "Cancel Draft", outlined = true, onClick = { viewModel.cancelDraft(po.id) })
                }
            }
        }
    }
}

// SCREEN 40: Purchase History
@Composable
fun PurchaseHistoryScreen(
    onBack: () -> Unit,
    onOpenInvoice: (Long) -> Unit,
    viewModel: PurchaseViewModel
) {
    val purchases by viewModel.purchases.collectAsState()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Purchase History", subtitle = "${purchases.size} purchase order(s)", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            if (purchases.isEmpty()) {
                item { AppEmptyStateCard("No Purchase Records", "All supplier invoices appear here.") }
            } else {
                items(purchases, key = { it.id }) { po ->
                    PurchaseSummaryCard(po) { onOpenInvoice(po.id) }
                }
            }
        }
    }
}

@Composable
private fun PurchaseSummaryCard(po: Purchase, onClick: () -> Unit) {
    AppCard(onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(po.supplierName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text("${po.invoiceNumber} • ${FormatUtils.formatDate(po.purchaseDate)}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(FormatUtils.formatCurrency(po.totalAmount), style = AppTypography.TitleMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.DeepPurple)
                when (po.status) {
                    PurchaseStatus.CONFIRMED -> AppSuccessBadge("Confirmed")
                    PurchaseStatus.DRAFT -> AppWarningBadge("Draft")
                    PurchaseStatus.CANCELLED -> AppErrorBadge("Cancelled")
                }
            }
        }
    }
}

@Composable
private fun PurchaseTotalLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = AppTypography.BodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
