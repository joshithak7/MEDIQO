package com.example.mediqo.presentation.inventory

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.mediqo.domain.model.ExpiryStatus
import com.example.mediqo.navigation.Routes
import com.example.mediqo.presentation.components.AppCard
import com.example.mediqo.presentation.components.AppConfirmationDialog
import com.example.mediqo.presentation.components.AppDatePickerField
import com.example.mediqo.presentation.components.AppDropdownField
import com.example.mediqo.presentation.components.AppEmptyStateCard
import com.example.mediqo.presentation.components.AppErrorBadge
import com.example.mediqo.presentation.components.AppErrorStateCard
import com.example.mediqo.presentation.components.AppLavenderBadge
import com.example.mediqo.presentation.components.AppLavenderButton
import com.example.mediqo.presentation.components.AppLavenderCard
import com.example.mediqo.presentation.components.AppLoadingScreen
import com.example.mediqo.presentation.components.AppPrimaryButton
import com.example.mediqo.presentation.components.AppSearchField
import com.example.mediqo.presentation.components.AppSectionHeader
import com.example.mediqo.presentation.components.AppSuccessBadge
import com.example.mediqo.presentation.components.AppTextField
import com.example.mediqo.presentation.components.AppTopBar
import com.example.mediqo.presentation.components.AppWarningBadge
import com.example.mediqo.presentation.components.FormatUtils
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import java.time.LocalDate

private val defaultCategories = listOf("Analgesic", "Antibiotic", "Antihistamine", "Cardiac", "Diabetes", "Gastro", "Respiratory", "Supplements", "Wellness")

// SCREEN 16: Inventory Overview
@Composable
fun InventoryOverviewScreen(
    onNavigate: (String) -> Unit,
    innerPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val medicines by viewModel.filteredMedicines.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val selectedCat by viewModel.selectedCategory.collectAsState()
    val cats by viewModel.categories.collectAsState()
    val chipCats = remember(cats) { listOf("All") + cats }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigate(Routes.INVENTORY_ADD) },
                containerColor = AppColors.PrimaryPurple,
                contentColor = AppColors.Surface,
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add medicine")
            }
        }
    ) { scaffoldPadding ->
        Column(modifier = Modifier.fillMaxSize()) {
            AppTopBar(
                title = "StockSync",
                subtitle = "${medicines.size} medicine(s) in catalog",
                actions = {
                    IconButton(onClick = { onNavigate(Routes.INVENTORY_MOVEMENTS) }) {
                        Icon(Icons.Rounded.History, contentDescription = "Stock movement history", tint = AppColors.Surface)
                    }
                }
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = AppDimensions.ScreenPadding,
                    end = AppDimensions.ScreenPadding,
                    top = AppDimensions.SpaceMD,
                    bottom = innerPadding.calculateBottomPadding() + scaffoldPadding.calculateBottomPadding() + 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
            ) {
                item {
                    AppSearchField(
                        query = query,
                        onQueryChange = viewModel::setSearch,
                        placeholder = "Search medicine, generic, manufacturer, batch..."
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(chipCats) { category ->
                            FilterChip(
                                selected = selectedCat == category,
                                onClick = { viewModel.setCategory(category) },
                                label = { Text(category, style = AppTypography.LabelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.PrimaryPurple,
                                    selectedLabelColor = AppColors.Surface,
                                    containerColor = AppColors.Surface
                                )
                            )
                        }
                    }
                }
                if (medicines.isEmpty()) {
                    item {
                        AppEmptyStateCard(
                            title = "No Medicines Found",
                            message = "Try adjusting your search filter or add a new medicine.",
                            icon = Icons.Rounded.Medication,
                            actionLabel = "Add Medicine",
                            onActionClick = { onNavigate(Routes.INVENTORY_ADD) }
                        )
                    }
                } else {
                    items(medicines, key = { it.medicine.id }) { item ->
                        AppCard(onClick = { onNavigate(Routes.inventoryDetail(item.medicine.id)) }) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.medicine.name, style = AppTypography.TitleLarge, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${item.medicine.genericName} • ${item.medicine.manufacturer}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AppLavenderBadge(item.medicine.category)
                                        if (item.expiredQuantity > 0) AppErrorBadge("${item.expiredQuantity} exp")
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(FormatUtils.formatCurrency(item.medicine.sellingPrice), style = AppTypography.TitleMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.DeepPurple)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    when {
                                        item.isCriticalStock -> AppErrorBadge("${item.saleableQuantity} qty")
                                        item.isLowStock -> AppWarningBadge("${item.saleableQuantity} qty")
                                        else -> AppSuccessBadge("${item.saleableQuantity} qty")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// SCREEN 17: Medicine Details
@Composable
fun MedicineDetailsScreen(
    medicineId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenBatch: (Long) -> Unit,
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val item by viewModel.observeMedicine(medicineId).collectAsState(initial = null)
    var showDelete by remember { mutableStateOf(false) }
    var showAddBatch by remember { mutableStateOf(false) }
    var newBatchNo by remember { mutableStateOf("") }
    var newBatchQty by remember { mutableStateOf("") }
    var newBatchExpiry by remember { mutableStateOf(LocalDate.now().plusMonths(12).toString()) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { if (it is InventoryUiEvent.Deleted) onBack() }
    }

    val medData = item ?: run { AppLoadingScreen("Loading medicine..."); return }
    val med = medData.medicine

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = med.name,
            subtitle = med.genericName,
            onBackClick = onBack,
            actions = {
                IconButton(onClick = { onEdit(med.id) }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit medicine", tint = AppColors.Surface)
                }
                IconButton(onClick = { showDelete = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete medicine", tint = AppColors.Surface)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppLavenderCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Saleable Stock", style = AppTypography.LabelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${medData.saleableQuantity} ${med.unit}", style = AppTypography.HeadlineLarge, color = AppColors.DeepPurple)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Min Threshold", style = AppTypography.LabelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${med.minStockThreshold}", style = AppTypography.HeadlineMedium, color = AppColors.PrimaryPurple)
                        }
                    }
                    if (medData.expiredQuantity > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        AppErrorBadge("${medData.expiredQuantity} expired unit(s) separated from saleable stock")
                    }
                }
            }
            item {
                AppCard {
                    DetailRow("Category", med.category)
                    DetailRow("Manufacturer", med.manufacturer)
                    DetailRow("Supplier", med.supplierName.ifBlank { "Unassigned" })
                    DetailRow("Purchase Price", FormatUtils.formatCurrency(med.purchasePrice))
                    DetailRow("Selling Price", FormatUtils.formatCurrency(med.sellingPrice))
                    DetailRow("GST", FormatUtils.formatPercent(med.gstPercent))
                }
            }
            item {
                AppSectionHeader("Batch-wise Inventory (${medData.batches.size})", actionText = "+ Add Batch", onActionClick = { showAddBatch = !showAddBatch })
            }
            if (showAddBatch) {
                item {
                    AppCard {
                        AppTextField(newBatchNo, { newBatchNo = it }, "Batch Number")
                        Spacer(modifier = Modifier.height(8.dp))
                        AppTextField(newBatchQty, { newBatchQty = it }, "Quantity", keyboardType = KeyboardType.Number)
                        Spacer(modifier = Modifier.height(8.dp))
                        AppDatePickerField("Expiry Date", newBatchExpiry, { newBatchExpiry = it })
                        Spacer(modifier = Modifier.height(10.dp))
                        AppPrimaryButton(text = "Save Batch", onClick = {
                            val q = newBatchQty.toIntOrNull() ?: 0
                            if (newBatchNo.isNotBlank() && q > 0) {
                                viewModel.addNewBatch(med.id, newBatchNo, newBatchExpiry, q, med.purchasePrice, med.sellingPrice)
                                showAddBatch = false; newBatchNo = ""; newBatchQty = ""
                            }
                        })
                    }
                }
            }
            items(medData.batches, key = { it.id }) { batch ->
                val expired = runCatching { LocalDate.parse(batch.expiryDate).isBefore(LocalDate.now()) }.getOrDefault(false)
                AppCard(onClick = { onOpenBatch(batch.id) }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Batch ${batch.batchNumber}", style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Expiry: ${FormatUtils.formatDate(batch.expiryDate)}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${batch.quantity} units", style = AppTypography.TitleSmall, color = AppColors.DeepPurple)
                            if (expired || batch.isQuarantined) AppErrorBadge("Expired/Isolated") else AppSuccessBadge("Active")
                        }
                    }
                }
            }
        }
    }

    if (showDelete) {
        AppConfirmationDialog(
            title = "Delete ${med.name}?",
            message = "This removes the medicine and its batch entries from inventory.",
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = { showDelete = false; viewModel.deleteMedicine(med.id) },
            onDismiss = { showDelete = false }
        )
    }
}

// SCREEN 18: Add New Medicine
@Composable
fun AddNewMedicineScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val f by viewModel.form.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.resetForm()
        viewModel.events.collect { if (it is InventoryUiEvent.Saved) onSaved() }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = "Add New Medicine", subtitle = "Catalog & initial batch", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (f.generalError != null) item { AppErrorStateCard(f.generalError!!) }
            item {
                AppCard {
                    AppTextField(f.name, { s -> viewModel.updateForm { it.copy(name = s) } }, "Medicine Name", errorText = f.fieldErrors["name"])
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(f.genericName, { s -> viewModel.updateForm { it.copy(genericName = s) } }, "Generic Name", errorText = f.fieldErrors["genericName"])
                    Spacer(modifier = Modifier.height(10.dp))
                    AppDropdownField("Category", f.category, defaultCategories, { it }, { c -> viewModel.updateForm { it.copy(category = c) } }, errorText = f.fieldErrors["category"])
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(f.manufacturer, { s -> viewModel.updateForm { it.copy(manufacturer = s) } }, "Manufacturer", errorText = f.fieldErrors["manufacturer"])
                    Spacer(modifier = Modifier.height(10.dp))
                    AppDropdownField("Preferred Supplier", suppliers.firstOrNull { it.id == f.supplierId }, suppliers, { it.businessName }, { sup -> viewModel.updateForm { it.copy(supplierId = sup.id) } }, placeholder = "Optional")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(f.purchasePrice, { s -> viewModel.updateForm { it.copy(purchasePrice = s) } }, "Buy Price", keyboardType = KeyboardType.Decimal, errorText = f.fieldErrors["purchasePrice"], modifier = Modifier.weight(1f))
                        AppTextField(f.sellingPrice, { s -> viewModel.updateForm { it.copy(sellingPrice = s) } }, "Sell Price", keyboardType = KeyboardType.Decimal, errorText = f.fieldErrors["sellingPrice"], modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(f.threshold, { s -> viewModel.updateForm { it.copy(threshold = s) } }, "Min Stock Threshold", keyboardType = KeyboardType.Number, errorText = f.fieldErrors["threshold"])
                }
            }
            item {
                AppCard {
                    Text("Initial Batch Details", style = AppTypography.TitleMedium, color = AppColors.DeepPurple)
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(f.batchNumber, { s -> viewModel.updateForm { it.copy(batchNumber = s) } }, "Batch Number", errorText = f.fieldErrors["batchNumber"])
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(f.initialQuantity, { s -> viewModel.updateForm { it.copy(initialQuantity = s) } }, "Available Quantity", keyboardType = KeyboardType.Number, errorText = f.fieldErrors["quantity"])
                    Spacer(modifier = Modifier.height(10.dp))
                    AppDatePickerField("Expiry Date", f.expiryDate, { d -> viewModel.updateForm { it.copy(expiryDate = d) } }, errorText = f.fieldErrors["expiryDate"])
                }
            }
            item {
                AppPrimaryButton("Save Medicine", isLoading = f.isSaving, onClick = viewModel::saveNewMedicine)
            }
        }
    }
}

// SCREEN 19: Edit Medicine and Update Stock
@Composable
fun EditMedicineStockScreen(
    medicineId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val f by viewModel.form.collectAsState()
    val medData by viewModel.observeMedicine(medicineId).collectAsState(initial = null)
    val suppliers by viewModel.suppliers.collectAsState()

    LaunchedEffect(medicineId) { viewModel.loadForEdit(medicineId) }
    LaunchedEffect(Unit) {
        viewModel.events.collect { if (it is InventoryUiEvent.Saved) onSaved() }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = "Edit Medicine & Stock", subtitle = f.name, onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (f.generalError != null) item { AppErrorStateCard(f.generalError!!) }
            item {
                AppCard {
                    AppTextField(f.name, { s -> viewModel.updateForm { it.copy(name = s) } }, "Medicine Name", errorText = f.fieldErrors["name"])
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(f.genericName, { s -> viewModel.updateForm { it.copy(genericName = s) } }, "Generic Name", errorText = f.fieldErrors["genericName"])
                    Spacer(modifier = Modifier.height(10.dp))
                    AppDropdownField("Category", f.category, defaultCategories, { it }, { c -> viewModel.updateForm { it.copy(category = c) } })
                    Spacer(modifier = Modifier.height(10.dp))
                    AppDropdownField("Supplier", suppliers.firstOrNull { it.id == f.supplierId }, suppliers, { it.businessName }, { sup -> viewModel.updateForm { it.copy(supplierId = sup.id) } })
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(f.purchasePrice, { s -> viewModel.updateForm { it.copy(purchasePrice = s) } }, "Buy Price", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        AppTextField(f.sellingPrice, { s -> viewModel.updateForm { it.copy(sellingPrice = s) } }, "Sell Price", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(f.threshold, { s -> viewModel.updateForm { it.copy(threshold = s) } }, "Min Stock Threshold", keyboardType = KeyboardType.Number)
                    Spacer(modifier = Modifier.height(12.dp))
                    AppPrimaryButton("Update Medicine Info", isLoading = f.isSaving, onClick = viewModel::saveMedicineEdits)
                }
            }
            if (medData != null) {
                item { AppSectionHeader("Quick Batch Stock Adjustment") }
                items(medData!!.batches, key = { it.id }) { batch ->
                    var qtyText by remember(batch.quantity) { mutableStateOf(batch.quantity.toString()) }
                    var reason by remember { mutableStateOf("Cycle count adjustment") }
                    AppCard {
                        Text("Batch ${batch.batchNumber} (Exp ${batch.expiryDate})", style = AppTypography.TitleSmall, color = AppColors.DeepPurple)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppTextField(qtyText, { qtyText = it }, "Qty", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                            AppLavenderButton("Apply", onClick = {
                                val next = qtyText.toIntOrNull()
                                if (next != null && next >= 0) viewModel.adjustBatchStock(batch.id, next, reason)
                            })
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        AppTextField(reason, { reason = it }, "Adjustment Reason")
                    }
                }
            }
        }
    }
}

// SCREEN 20: Stock Movement History
@Composable
fun StockMovementHistoryScreen(
    onBack: () -> Unit,
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val movements by viewModel.movements.collectAsState()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Stock Movement History", subtitle = "${movements.size} ledger record(s)", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            if (movements.isEmpty()) {
                item { AppEmptyStateCard("No Movements Recorded", "Stock updates from purchases, sales, and adjustments appear here.") }
            } else {
                items(movements, key = { it.id }) { mv ->
                    AppCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mv.medicineName.ifBlank { "Medicine" }, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${mv.movementType.label} • Batch ${mv.batchNumber}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${mv.notes} • ${FormatUtils.formatTimestamp(mv.createdAt)}", style = AppTypography.LabelSmall, color = AppColors.TextMuted)
                            }
                            if (mv.quantityChange >= 0) {
                                AppSuccessBadge("+${mv.quantityChange}")
                            } else {
                                AppErrorBadge("${mv.quantityChange}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
