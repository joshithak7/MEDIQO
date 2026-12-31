package com.example.mediqo.presentation.supplier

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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediqo.domain.model.Purchase
import com.example.mediqo.domain.model.Supplier
import com.example.mediqo.domain.repository.SupplierRepository
import com.example.mediqo.domain.usecase.ValidateSupplierUseCase
import com.example.mediqo.navigation.Routes
import com.example.mediqo.presentation.components.AppCard
import com.example.mediqo.presentation.components.AppConfirmationDialog
import com.example.mediqo.presentation.components.AppEmptyStateCard
import com.example.mediqo.presentation.components.AppErrorBadge
import com.example.mediqo.presentation.components.AppErrorStateCard
import com.example.mediqo.presentation.components.AppLavenderButton
import com.example.mediqo.presentation.components.AppLavenderCard
import com.example.mediqo.presentation.components.AppLoadingScreen
import com.example.mediqo.presentation.components.AppPrimaryButton
import com.example.mediqo.presentation.components.AppSearchField
import com.example.mediqo.presentation.components.AppSuccessBadge
import com.example.mediqo.presentation.components.AppTextField
import com.example.mediqo.presentation.components.AppTopBar
import com.example.mediqo.presentation.components.FormatUtils
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SupplierFormState(
    val id: Long = 0,
    val supplierCode: String = "",
    val businessName: String = "",
    val contactPerson: String = "",
    val phone: String = "",
    val email: String = "",
    val city: String = "",
    val state: String = "",
    val address: String = "",
    val leadTimeDays: String = "3",
    val paymentTerms: String = "Net 30",
    val isActive: Boolean = true,
    val errors: Map<String, String> = emptyMap(),
    val generalError: String? = null,
    val isSaving: Boolean = false
)

sealed interface SupplierUiEvent {
    data object Saved : SupplierUiEvent
    data object Deleted : SupplierUiEvent
}

@HiltViewModel
class SupplierViewModel @Inject constructor(
    private val supplierRepository: SupplierRepository,
    private val validator: ValidateSupplierUseCase
) : ViewModel() {
    private val _search = MutableStateFlow("")
    val search = _search.asStateFlow()

    val suppliers: StateFlow<List<Supplier>> = combine(
        supplierRepository.observeSuppliers(),
        _search
    ) { list, q ->
        val term = q.trim().lowercase()
        if (term.isEmpty()) list else list.filter {
            it.businessName.lowercase().contains(term) ||
                it.contactPerson.lowercase().contains(term) ||
                it.city.lowercase().contains(term) ||
                it.supplierCode.lowercase().contains(term)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _form = MutableStateFlow(SupplierFormState())
    val form = _form.asStateFlow()

    private val _events = MutableSharedFlow<SupplierUiEvent>()
    val events = _events.asSharedFlow()

    fun setSearch(q: String) { _search.value = q }
    fun observeSupplier(id: Long): Flow<Supplier?> = supplierRepository.observeSupplier(id)
    fun observePurchases(id: Long): Flow<List<Purchase>> = supplierRepository.observeSupplierPurchases(id)
    fun updateForm(transform: (SupplierFormState) -> SupplierFormState) = _form.update { transform(it).copy(generalError = null) }
    fun resetForm() { _form.value = SupplierFormState() }

    fun loadForEdit(id: Long) {
        viewModelScope.launch {
            val s = supplierRepository.observeSupplier(id).firstOrNull() ?: return@launch
            _form.value = SupplierFormState(
                id = s.id, supplierCode = s.supplierCode, businessName = s.businessName,
                contactPerson = s.contactPerson, phone = s.phone, email = s.email,
                city = s.city, state = s.state, address = s.address,
                leadTimeDays = s.leadTimeDays.toString(), paymentTerms = s.paymentTerms,
                isActive = s.isActive
            )
        }
    }

    fun saveSupplier(isEdit: Boolean) {
        val f = _form.value
        val errs = validator.validate(f.businessName, f.contactPerson, f.phone, f.email, f.city, f.state, f.leadTimeDays)
        if (errs.isNotEmpty()) {
            _form.update { it.copy(errors = errs) }
            return
        }
        viewModelScope.launch {
            _form.update { it.copy(isSaving = true, errors = emptyMap()) }
            val model = Supplier(
                id = if (isEdit) f.id else 0,
                supplierCode = f.supplierCode,
                businessName = f.businessName.trim(),
                contactPerson = f.contactPerson.trim(),
                phone = f.phone.trim(),
                email = f.email.trim(),
                city = f.city.trim(),
                state = f.state.trim(),
                address = f.address.trim(),
                leadTimeDays = f.leadTimeDays.toInt(),
                paymentTerms = f.paymentTerms.trim().ifBlank { "Net 30" },
                isActive = f.isActive
            )
            val result = if (isEdit) supplierRepository.updateSupplier(model) else supplierRepository.addSupplier(model).map {}
            result.onSuccess {
                _form.update { it.copy(isSaving = false) }
                _events.emit(SupplierUiEvent.Saved)
            }.onFailure { err ->
                _form.update { it.copy(isSaving = false, generalError = err.message) }
            }
        }
    }

    fun deleteSupplier(id: Long) {
        viewModelScope.launch {
            supplierRepository.deleteSupplier(id)
                .onSuccess { _events.emit(SupplierUiEvent.Deleted) }
                .onFailure { err -> _form.update { it.copy(generalError = "Cannot delete supplier linked to purchase records.") } }
        }
    }
}

// SCREEN 31: Supplier Directory
@Composable
fun SupplierDirectoryScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: SupplierViewModel = hiltViewModel()
) {
    val suppliers by viewModel.suppliers.collectAsState()
    val query by viewModel.search.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigate(Routes.SUPPLIER_ADD) },
                containerColor = AppColors.PrimaryPurple,
                contentColor = AppColors.Surface
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add supplier")
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize()) {
            AppTopBar(title = "SupplierConnect", subtitle = "${suppliers.size} registered supplier(s)", onBackClick = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = pad.calculateBottomPadding() + 88.dp),
                verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
            ) {
                item { AppSearchField(query, viewModel::setSearch, "Search supplier name, contact, city...") }
                if (suppliers.isEmpty()) {
                    item { AppEmptyStateCard("No Suppliers", "Add a verified pharmaceutical distributor.", icon = Icons.Rounded.LocalShipping, actionLabel = "Add Supplier", onActionClick = { onNavigate(Routes.SUPPLIER_ADD) }) }
                } else {
                    items(suppliers, key = { it.id }) { s ->
                        AppCard(onClick = { onNavigate(Routes.supplierProfile(s.id)) }) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.businessName, style = AppTypography.TitleLarge, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${s.supplierCode} • ${s.contactPerson}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${s.city}, ${s.state} • Lead ${s.leadTimeDays}d", style = AppTypography.LabelSmall, color = AppColors.TextMuted)
                                }
                                if (s.isActive) AppSuccessBadge("Active") else AppErrorBadge("Inactive")
                            }
                        }
                    }
                }
            }
        }
    }
}

// SCREEN 32: Supplier Profile
@Composable
fun SupplierProfileScreen(
    supplierId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onViewHistory: (Long) -> Unit,
    viewModel: SupplierViewModel = hiltViewModel()
) {
    val supplier = viewModel.observeSupplier(supplierId).collectAsState(initial = null).value
        ?: run { AppLoadingScreen("Loading supplier..."); return }
    val purchases by viewModel.observePurchases(supplierId).collectAsState(initial = emptyList())
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { if (it is SupplierUiEvent.Deleted) onBack() }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = supplier.businessName,
            subtitle = supplier.supplierCode,
            onBackClick = onBack,
            actions = {
                IconButton(onClick = { onEdit(supplier.id) }) { Icon(Icons.Rounded.Edit, "Edit", tint = AppColors.Surface) }
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, "Delete", tint = AppColors.Surface) }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppLavenderCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(supplier.contactPerson, style = AppTypography.HeadlineMedium, color = AppColors.DeepPurple)
                            Text("${supplier.city}, ${supplier.state}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (supplier.isActive) AppSuccessBadge("Active") else AppErrorBadge("Inactive")
                    }
                }
            }
            item {
                AppCard {
                    SupplierInfoRow("Phone", supplier.phone)
                    SupplierInfoRow("Email", supplier.email)
                    SupplierInfoRow("Address", supplier.address)
                    SupplierInfoRow("Lead Time", "${supplier.leadTimeDays} day(s)")
                    SupplierInfoRow("Payment Terms", supplier.paymentTerms)
                    SupplierInfoRow("Total Orders", purchases.size.toString())
                }
            }
            item {
                AppPrimaryButton(text = "View Purchase History (${purchases.size})", icon = Icons.Rounded.History, onClick = { onViewHistory(supplier.id) })
            }
        }
    }

    if (confirmDelete) {
        AppConfirmationDialog(
            title = "Delete Supplier?",
            message = "Suppliers with existing purchase orders cannot be deleted to preserve ledger integrity.",
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = { confirmDelete = false; viewModel.deleteSupplier(supplier.id) },
            onDismiss = { confirmDelete = false }
        )
    }
}

// SCREEN 33: Add Supplier
@Composable
fun AddSupplierScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: SupplierViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.resetForm()
        viewModel.events.collect { if (it is SupplierUiEvent.Saved) onSaved() }
    }
    SupplierFormContent(title = "Add Supplier", isEdit = false, onBack = onBack, viewModel = viewModel)
}

// SCREEN 34: Edit Supplier
@Composable
fun EditSupplierScreen(
    supplierId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: SupplierViewModel = hiltViewModel()
) {
    LaunchedEffect(supplierId) { viewModel.loadForEdit(supplierId) }
    LaunchedEffect(Unit) {
        viewModel.events.collect { if (it is SupplierUiEvent.Saved) onSaved() }
    }
    SupplierFormContent(title = "Edit Supplier", isEdit = true, onBack = onBack, viewModel = viewModel)
}

@Composable
private fun SupplierFormContent(
    title: String,
    isEdit: Boolean,
    onBack: () -> Unit,
    viewModel: SupplierViewModel
) {
    val f by viewModel.form.collectAsState()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = title, subtitle = "SupplierConnect", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (f.generalError != null) item { AppErrorStateCard(f.generalError!!) }
            item {
                AppCard {
                    AppTextField(f.businessName, { s -> viewModel.updateForm { it.copy(businessName = s) } }, "Business Name", errorText = f.errors["businessName"])
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(f.contactPerson, { s -> viewModel.updateForm { it.copy(contactPerson = s) } }, "Contact Person", errorText = f.errors["contactPerson"])
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(f.phone, { s -> viewModel.updateForm { it.copy(phone = s) } }, "Phone Number", keyboardType = KeyboardType.Phone, errorText = f.errors["phone"])
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(f.email, { s -> viewModel.updateForm { it.copy(email = s) } }, "Email Address", keyboardType = KeyboardType.Email, errorText = f.errors["email"])
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(f.city, { s -> viewModel.updateForm { it.copy(city = s) } }, "City", errorText = f.errors["city"], modifier = Modifier.weight(1f))
                        AppTextField(f.state, { s -> viewModel.updateForm { it.copy(state = s) } }, "State", errorText = f.errors["state"], modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(f.address, { s -> viewModel.updateForm { it.copy(address = s) } }, "Complete Address", singleLine = false, maxLines = 2)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(f.leadTimeDays, { s -> viewModel.updateForm { it.copy(leadTimeDays = s) } }, "Lead Time (days)", keyboardType = KeyboardType.Number, errorText = f.errors["leadTime"], modifier = Modifier.weight(1f))
                        AppTextField(f.paymentTerms, { s -> viewModel.updateForm { it.copy(paymentTerms = s) } }, "Payment Terms", modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active Supplier", style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Switch(checked = f.isActive, onCheckedChange = { v -> viewModel.updateForm { it.copy(isActive = v) } }, colors = SwitchDefaults.colors(checkedThumbColor = AppColors.Surface, checkedTrackColor = AppColors.SuccessGreen))
                    }
                }
            }
            item {
                AppPrimaryButton(text = if (isEdit) "Update Supplier" else "Save Supplier", isLoading = f.isSaving, onClick = { viewModel.saveSupplier(isEdit) })
            }
        }
    }
}

// SCREEN 35: Supplier Purchase History
@Composable
fun SupplierPurchaseHistoryScreen(
    supplierId: Long,
    onBack: () -> Unit,
    onOpenInvoice: (Long) -> Unit,
    viewModel: SupplierViewModel = hiltViewModel()
) {
    val supplier = viewModel.observeSupplier(supplierId).collectAsState(initial = null).value
    val purchases by viewModel.observePurchases(supplierId).collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Purchase History", subtitle = supplier?.businessName ?: "Supplier", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            if (purchases.isEmpty()) {
                item { AppEmptyStateCard("No Purchase Orders", "Purchases recorded from this supplier appear here.") }
            } else {
                items(purchases, key = { it.id }) { po ->
                    AppCard(onClick = { onOpenInvoice(po.id) }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(po.invoiceNumber, style = AppTypography.TitleMedium, color = AppColors.DeepPurple)
                                Text(FormatUtils.formatDate(po.purchaseDate), style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(FormatUtils.formatCurrency(po.totalAmount), style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                                AppSuccessBadge(po.status.label)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupplierInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value.ifBlank { "—" }, style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
