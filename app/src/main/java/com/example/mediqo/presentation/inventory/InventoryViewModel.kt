package com.example.mediqo.presentation.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediqo.domain.model.Medicine
import com.example.mediqo.domain.model.MedicineBatch
import com.example.mediqo.domain.model.MedicineWithBatches
import com.example.mediqo.domain.model.StockMovement
import com.example.mediqo.domain.model.Supplier
import com.example.mediqo.domain.repository.InventoryRepository
import com.example.mediqo.domain.repository.SupplierRepository
import com.example.mediqo.domain.usecase.ValidateMedicineUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class InventoryFormState(
    val id: Long = 0,
    val name: String = "",
    val genericName: String = "",
    val category: String = "Analgesic",
    val manufacturer: String = "",
    val unit: String = "Strip (10)",
    val supplierId: Long? = null,
    val purchasePrice: String = "",
    val sellingPrice: String = "",
    val threshold: String = "20",
    val gstPercent: String = "12",
    val batchNumber: String = "",
    val expiryDate: String = LocalDate.now().plusMonths(12).toString(),
    val initialQuantity: String = "",
    val adjustReason: String = "",
    val description: String = "",
    val fieldErrors: Map<String, String> = emptyMap(),
    val generalError: String? = null,
    val isSaving: Boolean = false
)

sealed interface InventoryUiEvent {
    data object Saved : InventoryUiEvent
    data object Deleted : InventoryUiEvent
}

@HiltViewModel
class InventoryViewModel @Inject constructor(
    private val inventoryRepository: InventoryRepository,
    supplierRepository: SupplierRepository,
    private val validator: ValidateMedicineUseCase
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory = _selectedCategory.asStateFlow()

    val categories: StateFlow<List<String>> = inventoryRepository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suppliers: StateFlow<List<Supplier>> = supplierRepository.observeSuppliers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredMedicines: StateFlow<List<MedicineWithBatches>> = combine(
        inventoryRepository.observeMedicinesWithBatches(),
        _searchQuery,
        _selectedCategory
    ) { list, query, cat ->
        list.filter { item ->
            val matchesCat = cat == "All" || item.medicine.category.equals(cat, ignoreCase = true)
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                item.medicine.name.lowercase().contains(q) ||
                item.medicine.genericName.lowercase().contains(q) ||
                item.medicine.manufacturer.lowercase().contains(q) ||
                item.batches.any { it.batchNumber.lowercase().contains(q) }
            matchesCat && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movements: StateFlow<List<StockMovement>> = inventoryRepository.observeStockMovements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _form = MutableStateFlow(InventoryFormState())
    val form = _form.asStateFlow()

    private val _events = MutableSharedFlow<InventoryUiEvent>()
    val events = _events.asSharedFlow()

    fun observeMedicine(id: Long) = inventoryRepository.observeMedicineWithBatches(id)

    fun setSearch(q: String) { _searchQuery.value = q }
    fun setCategory(c: String) { _selectedCategory.value = c }

    fun updateForm(transform: (InventoryFormState) -> InventoryFormState) {
        _form.update { transform(it).copy(generalError = null) }
    }

    fun loadForEdit(medicineId: Long) {
        viewModelScope.launch {
            val med = inventoryRepository.getMedicine(medicineId) ?: return@launch
            _form.value = InventoryFormState(
                id = med.id,
                name = med.name,
                genericName = med.genericName,
                category = med.category,
                manufacturer = med.manufacturer,
                unit = med.unit,
                supplierId = med.supplierId,
                purchasePrice = med.purchasePrice.toString(),
                sellingPrice = med.sellingPrice.toString(),
                threshold = med.minStockThreshold.toString(),
                gstPercent = med.gstPercent.toString(),
                description = med.description
            )
        }
    }

    fun resetForm() { _form.value = InventoryFormState() }

    fun saveNewMedicine() {
        val f = _form.value
        val errors = validator.validate(
            name = f.name,
            genericName = f.genericName,
            category = f.category,
            manufacturer = f.manufacturer,
            purchasePriceText = f.purchasePrice,
            sellingPriceText = f.sellingPrice,
            thresholdText = f.threshold,
            initialBatchNo = f.batchNumber,
            initialQtyText = f.initialQuantity,
            initialExpiry = f.expiryDate
        )
        if (errors.isNotEmpty()) {
            _form.update { it.copy(fieldErrors = errors) }
            return
        }
        viewModelScope.launch {
            _form.update { it.copy(isSaving = true, fieldErrors = emptyMap()) }
            val medicine = Medicine(
                name = f.name.trim(),
                genericName = f.genericName.trim(),
                category = f.category.trim(),
                manufacturer = f.manufacturer.trim(),
                unit = f.unit.trim().ifBlank { "Strip" },
                supplierId = f.supplierId,
                minStockThreshold = f.threshold.toInt(),
                purchasePrice = f.purchasePrice.toDouble(),
                sellingPrice = f.sellingPrice.toDouble(),
                gstPercent = f.gstPercent.toDoubleOrNull() ?: 12.0,
                description = f.description.trim()
            )
            inventoryRepository.addMedicineWithBatch(
                medicine = medicine,
                batchNumber = f.batchNumber,
                expiryDate = f.expiryDate,
                quantity = f.initialQuantity.toInt()
            ).onSuccess {
                _form.update { it.copy(isSaving = false) }
                _events.emit(InventoryUiEvent.Saved)
            }.onFailure { err ->
                _form.update { it.copy(isSaving = false, generalError = err.message ?: "Failed to save medicine") }
            }
        }
    }

    fun saveMedicineEdits() {
        val f = _form.value
        val errors = validator.validate(
            name = f.name,
            genericName = f.genericName,
            category = f.category,
            manufacturer = f.manufacturer,
            purchasePriceText = f.purchasePrice,
            sellingPriceText = f.sellingPrice,
            thresholdText = f.threshold
        )
        if (errors.isNotEmpty()) {
            _form.update { it.copy(fieldErrors = errors) }
            return
        }
        viewModelScope.launch {
            _form.update { it.copy(isSaving = true, fieldErrors = emptyMap()) }
            inventoryRepository.updateMedicine(
                Medicine(
                    id = f.id,
                    name = f.name.trim(),
                    genericName = f.genericName.trim(),
                    category = f.category.trim(),
                    manufacturer = f.manufacturer.trim(),
                    unit = f.unit.trim(),
                    supplierId = f.supplierId,
                    minStockThreshold = f.threshold.toInt(),
                    purchasePrice = f.purchasePrice.toDouble(),
                    sellingPrice = f.sellingPrice.toDouble(),
                    gstPercent = f.gstPercent.toDoubleOrNull() ?: 12.0,
                    description = f.description.trim()
                )
            ).onSuccess {
                _form.update { it.copy(isSaving = false) }
                _events.emit(InventoryUiEvent.Saved)
            }.onFailure { err ->
                _form.update { it.copy(isSaving = false, generalError = err.message) }
            }
        }
    }

    fun adjustBatchStock(batchId: Long, newQuantity: Int, reason: String) {
        viewModelScope.launch {
            inventoryRepository.adjustBatchStock(batchId, newQuantity, reason)
                .onFailure { err -> _form.update { it.copy(generalError = err.message) } }
        }
    }

    fun addNewBatch(medicineId: Long, batchNo: String, expiryDate: String, qty: Int, cost: Double, sell: Double) {
        viewModelScope.launch {
            inventoryRepository.addBatchToMedicine(
                MedicineBatch(
                    medicineId = medicineId,
                    batchNumber = batchNo,
                    expiryDate = expiryDate,
                    quantity = qty,
                    purchasePrice = cost,
                    sellingPrice = sell
                )
            ).onFailure { err -> _form.update { it.copy(generalError = err.message) } }
        }
    }

    fun deleteMedicine(medicineId: Long) {
        viewModelScope.launch {
            inventoryRepository.deleteMedicine(medicineId)
                .onSuccess { _events.emit(InventoryUiEvent.Deleted) }
                .onFailure { err -> _form.update { it.copy(generalError = err.message) } }
        }
    }
}
