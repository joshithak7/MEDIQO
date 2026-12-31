package com.example.mediqo.presentation.billing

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediqo.data.util.InvoiceAndReportExporter
import com.example.mediqo.domain.model.BillingTotals
import com.example.mediqo.domain.model.CartItem
import com.example.mediqo.domain.model.MedicineWithBatches
import com.example.mediqo.domain.model.PaymentMethod
import com.example.mediqo.domain.model.PharmacyProfile
import com.example.mediqo.domain.model.SaleWithItems
import com.example.mediqo.domain.repository.AuthRepository
import com.example.mediqo.domain.repository.BillingRepository
import com.example.mediqo.domain.repository.InventoryRepository
import com.example.mediqo.domain.repository.SettingsRepository
import com.example.mediqo.domain.usecase.CalculateBillingTotalsUseCase
import com.example.mediqo.domain.usecase.CalculateExpiryStatusUseCase
import com.example.mediqo.navigation.Routes
import com.example.mediqo.presentation.components.AppCard
import com.example.mediqo.presentation.components.AppEmptyStateCard
import com.example.mediqo.presentation.components.AppErrorBadge
import com.example.mediqo.presentation.components.AppErrorStateCard
import com.example.mediqo.presentation.components.AppLavenderBadge
import com.example.mediqo.presentation.components.AppLavenderButton
import com.example.mediqo.presentation.components.AppLavenderCard
import com.example.mediqo.presentation.components.AppLoadingScreen
import com.example.mediqo.presentation.components.AppPrimaryButton
import com.example.mediqo.presentation.components.AppSearchField
import com.example.mediqo.presentation.components.AppSecondaryButton
import com.example.mediqo.presentation.components.AppSectionHeader
import com.example.mediqo.presentation.components.AppSuccessBadge
import com.example.mediqo.presentation.components.AppTextField
import com.example.mediqo.presentation.components.AppTopBar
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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BillingCartState(
    val customerName: String = "Walk-in Customer",
    val customerPhone: String = "",
    val discountPercentText: String = "0",
    val taxPercentText: String = "12",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val cartItems: List<CartItem> = emptyList(),
    val error: String? = null,
    val isSubmitting: Boolean = false
)

@HiltViewModel
class BillingViewModel @Inject constructor(
    private val billingRepository: BillingRepository,
    inventoryRepository: InventoryRepository,
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
    private val billingTotalsUseCase: CalculateBillingTotalsUseCase,
    val expiryUseCase: CalculateExpiryStatusUseCase
) : ViewModel() {

    val medicines: StateFlow<List<MedicineWithBatches>> = inventoryRepository.observeMedicinesWithBatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pharmacyProfile: StateFlow<PharmacyProfile> = settingsRepository.pharmacyProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PharmacyProfile())

    private val _state = MutableStateFlow(BillingCartState())
    val state = _state.asStateFlow()

    private val _generatedSale = MutableStateFlow<SaleWithItems?>(null)
    val generatedSale = _generatedSale.asStateFlow()

    private val _saleCompleted = MutableSharedFlow<Long>()
    val saleCompleted = _saleCompleted.asSharedFlow()

    fun computeTotals(s: BillingCartState = _state.value): BillingTotals =
        billingTotalsUseCase(
            items = s.cartItems,
            discountPercent = s.discountPercentText.toDoubleOrNull() ?: 0.0,
            taxPercent = s.taxPercentText.toDoubleOrNull() ?: 12.0
        )

    fun updateCustomer(name: String? = null, phone: String? = null, discount: String? = null, tax: String? = null, method: PaymentMethod? = null) {
        _state.update {
            it.copy(
                customerName = name ?: it.customerName,
                customerPhone = phone ?: it.customerPhone,
                discountPercentText = discount ?: it.discountPercentText,
                taxPercentText = tax ?: it.taxPercentText,
                paymentMethod = method ?: it.paymentMethod,
                error = null
            )
        }
    }

    fun addSaleableBatch(med: MedicineWithBatches) {
        val batch = med.batches.firstOrNull { expiryUseCase.isSaleable(it) }
        if (batch == null) {
            _state.update { it.copy(error = "No non-expired saleable stock available for ${med.medicine.name}.") }
            return
        }
        _state.update { curr ->
            val existing = curr.cartItems.firstOrNull { it.batchId == batch.id }
            val updated = if (existing != null) {
                if (existing.quantity + 1 > batch.quantity) {
                    return@update curr.copy(error = "Cannot exceed ${batch.quantity} available unit(s) in ${batch.batchNumber}.")
                }
                curr.cartItems.map { if (it.batchId == batch.id) it.copy(quantity = it.quantity + 1) else it }
            } else {
                curr.cartItems + CartItem(
                    medicineId = med.medicine.id,
                    medicineName = med.medicine.name,
                    batchId = batch.id,
                    batchNumber = batch.batchNumber,
                    availableQuantity = batch.quantity,
                    quantity = 1,
                    unitPrice = batch.sellingPrice,
                    unitCost = batch.purchasePrice,
                    gstPercent = med.medicine.gstPercent
                )
            }
            curr.copy(cartItems = updated, error = null)
        }
    }

    fun updateQuantity(batchId: Long, delta: Int) {
        _state.update { curr ->
            val target = curr.cartItems.firstOrNull { it.batchId == batchId } ?: return@update curr
            val nextQty = target.quantity + delta
            if (nextQty <= 0) {
                return@update curr.copy(cartItems = curr.cartItems.filterNot { it.batchId == batchId }, error = null)
            }
            if (nextQty > target.availableQuantity) {
                return@update curr.copy(error = "Only ${target.availableQuantity} unit(s) available in batch ${target.batchNumber}.")
            }
            curr.copy(
                cartItems = curr.cartItems.map { if (it.batchId == batchId) it.copy(quantity = nextQty) else it },
                error = null
            )
        }
    }

    fun removeFromCart(batchId: Long) {
        _state.update { it.copy(cartItems = it.cartItems.filterNot { c -> c.batchId == batchId }, error = null) }
    }

    fun confirmAndGenerateBill() {
        val s = _state.value
        val stockErr = billingTotalsUseCase.validateStock(s.cartItems)
        if (s.cartItems.isEmpty()) {
            _state.update { it.copy(error = "Add at least one medicine to generate a bill.") }
            return
        }
        if (stockErr != null) {
            _state.update { it.copy(error = stockErr) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, error = null) }
            val user = authRepository.currentSession.firstOrNull()?.pharmacist?.fullName ?: "Pharmacist"
            billingRepository.completeSale(
                customerName = s.customerName,
                customerPhone = s.customerPhone,
                cartItems = s.cartItems,
                discountPercent = s.discountPercentText.toDoubleOrNull() ?: 0.0,
                taxPercent = s.taxPercentText.toDoubleOrNull() ?: 12.0,
                paymentMethod = s.paymentMethod,
                createdBy = user
            ).onSuccess { saleWithItems ->
                _generatedSale.value = saleWithItems
                _state.value = BillingCartState()
                _saleCompleted.emit(saleWithItems.sale.id)
            }.onFailure { err ->
                _state.update { it.copy(isSubmitting = false, error = err.message ?: "Sale failed") }
            }
        }
    }

    fun loadSale(saleId: Long) {
        viewModelScope.launch { _generatedSale.value = billingRepository.getSaleWithItems(saleId) }
    }
}

// SCREEN 41: Create New Bill
@Composable
fun CreateNewBillScreen(
    onNavigate: (String) -> Unit,
    innerPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: BillingViewModel
) {
    val s by viewModel.state.collectAsState()
    val totals = viewModel.computeTotals(s)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(
            title = "QuickBill POS",
            subtitle = "Create new pharmacy invoice",
            actions = {
                IconButton(onClick = { onNavigate(Routes.BILLING_CART) }) {
                    Icon(Icons.Rounded.ShoppingCart, contentDescription = "Cart", tint = AppColors.Surface)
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
            if (s.error != null) item { AppErrorStateCard(s.error!!) }
            item {
                AppCard {
                    Text("Customer Details", style = AppTypography.TitleMedium, color = AppColors.DeepPurple)
                    Spacer(modifier = Modifier.height(8.dp))
                    AppTextField(s.customerName, { viewModel.updateCustomer(name = it) }, "Customer Name")
                    Spacer(modifier = Modifier.height(8.dp))
                    AppTextField(s.customerPhone, { viewModel.updateCustomer(phone = it) }, "Phone (optional)", keyboardType = KeyboardType.Phone)
                }
            }
            item {
                AppLavenderCard(onClick = { onNavigate(Routes.BILLING_SEARCH) }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Search & Add Medicines", style = AppTypography.TitleLarge, color = AppColors.DeepPurple)
                            Text("Only non-expired saleable stock is eligible.", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = AppColors.PrimaryPurple)
                    }
                }
            }
            item {
                AppCard {
                    AppSectionHeader("Cart Summary (${s.cartItems.size} items)", actionText = "Edit Cart", onActionClick = { onNavigate(Routes.BILLING_CART) })
                    Spacer(modifier = Modifier.height(8.dp))
                    BillingRow("Subtotal", FormatUtils.formatCurrency(totals.subtotal))
                    BillingRow("Discount (${s.discountPercentText}%)", "-${FormatUtils.formatCurrency(totals.discountAmount)}")
                    BillingRow("Tax (${s.taxPercentText}%)", FormatUtils.formatCurrency(totals.taxAmount))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Payable Total", style = AppTypography.TitleLarge, color = AppColors.DeepPurple)
                        Text(FormatUtils.formatCurrency(totals.grandTotal), style = AppTypography.HeadlineMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.PrimaryPurple)
                    }
                }
            }
            item {
                AppCard {
                    Text("Payment Method", style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMethod.entries.forEach { method ->
                            FilterChip(
                                selected = s.paymentMethod == method,
                                onClick = { viewModel.updateCustomer(method = method) },
                                label = { Text(method.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.PrimaryPurple,
                                    selectedLabelColor = AppColors.Surface
                                )
                            )
                        }
                    }
                    Text("Offline recording only (no live payment gateway attached).", style = AppTypography.LabelSmall, color = AppColors.TextMuted)
                }
            }
            item {
                AppPrimaryButton(
                    text = "Review Invoice Preview",
                    enabled = s.cartItems.isNotEmpty(),
                    onClick = { onNavigate(Routes.BILLING_PREVIEW) }
                )
            }
        }
    }
}

// SCREEN 42: Medicine Search (Billing)
@Composable
fun MedicineSearchBillScreen(
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    viewModel: BillingViewModel
) {
    val medicines by viewModel.medicines.collectAsState()
    val state by viewModel.state.collectAsState()
    var query by remember { mutableStateOf("") }
    val filtered = remember(medicines, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) medicines else medicines.filter {
            it.medicine.name.lowercase().contains(q) || it.medicine.genericName.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = "Search Medicines",
            subtitle = "${state.cartItems.sumOf { it.quantity }} unit(s) in cart",
            onBackClick = onBack,
            actions = {
                IconButton(onClick = onOpenCart) { Icon(Icons.Rounded.ShoppingCart, "Open Cart", tint = AppColors.Surface) }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            item { AppSearchField(query, { query = it }, "Search by brand or generic name...") }
            if (state.error != null) item { AppErrorStateCard(state.error!!) }
            items(filtered, key = { it.medicine.id }) { item ->
                AppCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.medicine.name, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${item.medicine.genericName} • ${FormatUtils.formatCurrency(item.medicine.sellingPrice)}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            if (item.saleableQuantity > 0) AppSuccessBadge("${item.saleableQuantity} saleable") else AppErrorBadge("Out of saleable stock")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        AppLavenderButton("Add", icon = Icons.Rounded.Add, enabled = item.saleableQuantity > 0, onClick = { viewModel.addSaleableBatch(item) })
                    }
                }
            }
            item {
                AppPrimaryButton(text = "Go to Billing Cart (${state.cartItems.size})", onClick = onOpenCart)
            }
        }
    }
}

// SCREEN 43: Billing Cart
@Composable
fun BillingCartScreen(
    onBack: () -> Unit,
    onAddMore: () -> Unit,
    onPreview: () -> Unit,
    viewModel: BillingViewModel
) {
    val s by viewModel.state.collectAsState()
    val totals = viewModel.computeTotals(s)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = "Billing Cart", subtitle = "${s.cartItems.size} line item(s)", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            if (s.error != null) item { AppErrorStateCard(s.error!!) }
            if (s.cartItems.isEmpty()) {
                item { AppEmptyStateCard("Cart Is Empty", "Search medicines to add items to the bill.", icon = Icons.Rounded.ShoppingCart, actionLabel = "Search Medicines", onActionClick = onAddMore) }
            } else {
                items(s.cartItems, key = { it.batchId }) { item ->
                    AppCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.medicineName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("Batch ${item.batchNumber} • ${item.availableQuantity} avail • ${FormatUtils.formatCurrency(item.unitPrice)}/unit", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.removeFromCart(item.batchId) }) {
                                Icon(Icons.Rounded.Delete, "Remove", tint = AppColors.ErrorRed)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.updateQuantity(item.batchId, -1) }) { Icon(Icons.Rounded.Remove, "Decrease") }
                                Text(item.quantity.toString(), style = AppTypography.TitleMedium, color = AppColors.DeepPurple)
                                IconButton(onClick = { viewModel.updateQuantity(item.batchId, 1) }) { Icon(Icons.Rounded.Add, "Increase") }
                            }
                            Text(FormatUtils.formatCurrency(item.lineTotal), style = AppTypography.TitleMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.PrimaryPurple)
                        }
                    }
                }
                item {
                    AppCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppTextField(s.discountPercentText, { viewModel.updateCustomer(discount = it) }, "Discount %", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                            AppTextField(s.taxPercentText, { viewModel.updateCustomer(tax = it) }, "GST / Tax %", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        BillingRow("Subtotal", FormatUtils.formatCurrency(totals.subtotal))
                        BillingRow("Discount", "-${FormatUtils.formatCurrency(totals.discountAmount)}")
                        BillingRow("Tax", FormatUtils.formatCurrency(totals.taxAmount))
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Payable", style = AppTypography.TitleLarge, color = AppColors.DeepPurple)
                            Text(FormatUtils.formatCurrency(totals.grandTotal), style = AppTypography.TitleLarge.copy(fontWeight = FontWeight.Bold), color = AppColors.PrimaryPurple)
                        }
                    }
                }
                item {
                    AppPrimaryButton(text = "Proceed to Invoice Preview", onClick = onPreview)
                    Spacer(modifier = Modifier.height(8.dp))
                    AppSecondaryButton(text = "Add More Medicines", onClick = onAddMore)
                }
            }
        }
    }
}

// SCREEN 44: Invoice Preview
@Composable
fun InvoicePreviewScreen(
    onBack: () -> Unit,
    onSaleGenerated: (Long) -> Unit,
    viewModel: BillingViewModel
) {
    val s by viewModel.state.collectAsState()
    val profile by viewModel.pharmacyProfile.collectAsState()
    val totals = viewModel.computeTotals(s)

    LaunchedEffect(Unit) {
        viewModel.saleCompleted.collect { saleId -> onSaleGenerated(saleId) }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Invoice Preview", subtitle = "Confirm before deducting stock", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (s.error != null) item { AppErrorStateCard(s.error!!) }
            item {
                AppCard {
                    Text(profile.pharmacyName, style = AppTypography.HeadlineMedium, color = AppColors.DeepPurple)
                    Text("DL: ${profile.drugLicenseNo} • GST: ${profile.gstNumber}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Bill To: ${s.customerName}", style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurface)
                    AppLavenderBadge("Payment: ${s.paymentMethod.label}")
                }
            }
            item {
                AppCard {
                    s.cartItems.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.medicineName, style = AppTypography.BodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${item.batchNumber} • ${item.quantity} × ${FormatUtils.formatCurrency(item.unitPrice)}", style = AppTypography.LabelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(FormatUtils.formatCurrency(item.lineTotal), style = AppTypography.TitleSmall, color = AppColors.DeepPurple)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    BillingRow("Subtotal", FormatUtils.formatCurrency(totals.subtotal))
                    BillingRow("Discount (${s.discountPercentText}%)", "-${FormatUtils.formatCurrency(totals.discountAmount)}")
                    BillingRow("Tax (${s.taxPercentText}%)", FormatUtils.formatCurrency(totals.taxAmount))
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Grand Total", style = AppTypography.TitleLarge, color = AppColors.DeepPurple)
                        Text(FormatUtils.formatCurrency(totals.grandTotal), style = AppTypography.HeadlineMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.PrimaryPurple)
                    }
                }
            }
            item {
                AppPrimaryButton(
                    text = "Confirm Sale & Deduct Stock",
                    isLoading = s.isSubmitting,
                    onClick = viewModel::confirmAndGenerateBill
                )
            }
        }
    }
}

// SCREEN 45: Generated Bill
@Composable
fun GeneratedBillScreen(
    saleId: Long,
    onDone: () -> Unit,
    viewModel: BillingViewModel
) {
    val context = LocalContext.current
    val profile by viewModel.pharmacyProfile.collectAsState()
    LaunchedEffect(saleId) { viewModel.loadSale(saleId) }
    val saleWithItems = viewModel.generatedSale.collectAsState().value ?: run { AppLoadingScreen("Loading invoice..."); return }
    val sale = saleWithItems.sale
    var exportStatus by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = sale.invoiceNumber, subtitle = "Sale confirmed & inventory updated", onBackClick = onDone)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppCard(containerColor = AppColors.SuccessGreenBg, borderColor = AppColors.SuccessGreen.copy(alpha = 0.4f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AppColors.SuccessGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Invoice Generated Successfully", style = AppTypography.TitleMedium, color = AppColors.SuccessGreen)
                            Text("Stock deducted atomically via Room transaction.", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                AppCard {
                    Text(profile.pharmacyName, style = AppTypography.HeadlineMedium, color = AppColors.DeepPurple)
                    Text("${sale.customerName} • ${FormatUtils.formatDate(sale.saleDate)}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    AppLavenderBadge(sale.paymentMethod.label)
                    Spacer(modifier = Modifier.height(10.dp))
                    saleWithItems.items.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.medicineName} (x${item.quantity})", style = AppTypography.BodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(FormatUtils.formatCurrency(item.lineTotal), style = AppTypography.TitleSmall, color = AppColors.DeepPurple)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    BillingRow("Subtotal", FormatUtils.formatCurrency(sale.subtotal))
                    BillingRow("Discount", "-${FormatUtils.formatCurrency(sale.discountAmount)}")
                    BillingRow("Tax", FormatUtils.formatCurrency(sale.taxAmount))
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Paid Total", style = AppTypography.TitleLarge, color = AppColors.DeepPurple)
                        Text(FormatUtils.formatCurrency(sale.totalAmount), style = AppTypography.HeadlineMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.SuccessGreen)
                    }
                }
            }
            if (exportStatus != null) {
                item { AppLavenderCard { Text(exportStatus!!, style = AppTypography.BodySmall, color = AppColors.DeepPurple) } }
            }
            item {
                AppPrimaryButton(text = "Share / Export PDF Invoice", icon = Icons.Rounded.Share, onClick = {
                    InvoiceAndReportExporter.generateInvoicePdf(context, saleWithItems, profile)
                        .onSuccess { file ->
                            exportStatus = "PDF created: ${file.name}"
                            InvoiceAndReportExporter.shareFile(context, file, "application/pdf", "Share Invoice PDF")
                        }
                        .onFailure { exportStatus = "PDF export failed: ${it.message}" }
                })
                Spacer(modifier = Modifier.height(8.dp))
                AppSecondaryButton(text = "Back to QuickBill / Home", onClick = onDone)
            }
        }
    }
}

@Composable
private fun BillingRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = AppTypography.BodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
