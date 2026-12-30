package com.example.mediqo.domain.usecase

import com.example.mediqo.domain.model.CartItem
import com.example.mediqo.domain.model.BillingTotals
import com.example.mediqo.domain.model.ExpiryStatus
import com.example.mediqo.domain.model.Medicine
import com.example.mediqo.domain.model.MedicineBatch
import com.example.mediqo.domain.model.ProfitBreakdown
import com.example.mediqo.domain.model.ReorderSuggestion
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Computes expiry classification relative to an explicit reference date (defaults to system LocalDate.now()).
 */
class CalculateExpiryStatusUseCase @Inject constructor() {
    fun classify(expiryDateIso: String, today: LocalDate = LocalDate.now()): ExpiryStatus {
        val expiry = runCatching { LocalDate.parse(expiryDateIso) }.getOrNull()
            ?: return ExpiryStatus.SAFE
        val daysRemaining = ChronoUnit.DAYS.between(today, expiry)
        return when {
            daysRemaining < 0 -> ExpiryStatus.EXPIRED
            daysRemaining <= 30 -> ExpiryStatus.NEAR_30
            daysRemaining <= 60 -> ExpiryStatus.NEAR_60
            daysRemaining <= 90 -> ExpiryStatus.NEAR_90
            else -> ExpiryStatus.SAFE
        }
    }

    fun daysUntilExpiry(expiryDateIso: String, today: LocalDate = LocalDate.now()): Long {
        val expiry = runCatching { LocalDate.parse(expiryDateIso) }.getOrNull() ?: return Long.MAX_VALUE
        return ChronoUnit.DAYS.between(today, expiry)
    }

    fun isSaleable(batch: MedicineBatch, today: LocalDate = LocalDate.now()): Boolean {
        return !batch.isQuarantined && batch.quantity > 0 && classify(batch.expiryDate, today) != ExpiryStatus.EXPIRED
    }
}

/**
 * Compares saleable stock (excluding expired batches) against minStockThreshold
 * and calculates suggested reorder quantities. Does NOT place orders automatically.
 */
class CalculateReorderSuggestionsUseCase @Inject constructor(
    private val expiryStatusUseCase: CalculateExpiryStatusUseCase
) {
    operator fun invoke(
        medicines: List<Medicine>,
        batchesByMedicineId: Map<Long, List<MedicineBatch>>,
        supplierNamesById: Map<Long, String>,
        today: LocalDate = LocalDate.now()
    ): List<ReorderSuggestion> {
        return medicines.mapNotNull { medicine ->
            val batches = batchesByMedicineId[medicine.id].orEmpty()
            val saleableQty = batches
                .filter { expiryStatusUseCase.isSaleable(it, today) }
                .sumOf { it.quantity }
            val threshold = medicine.minStockThreshold.coerceAtLeast(1)
            if (saleableQty <= threshold) {
                // Target replenishment = 2.5x threshold rounded to nearest 10
                val rawTarget = (threshold * 2.5) - saleableQty
                val suggested = max(10, ((rawTarget / 10.0).roundToInt() * 10))
                val critical = saleableQty == 0 || saleableQty <= (threshold * 0.4).toInt()
                ReorderSuggestion(
                    medicineId = medicine.id,
                    medicineName = medicine.name,
                    category = medicine.category,
                    currentQuantity = saleableQty,
                    minThreshold = threshold,
                    suggestedOrderQuantity = suggested,
                    estimatedUnitCost = medicine.purchasePrice,
                    estimatedOrderCost = suggested * medicine.purchasePrice,
                    preferredSupplierId = medicine.supplierId,
                    preferredSupplierName = medicine.supplierId?.let { supplierNamesById[it] } ?: medicine.supplierName.ifBlank { "Unassigned" },
                    isCritical = critical
                )
            } else {
                null
            }
        }.sortedWith(compareByDescending<ReorderSuggestion> { it.isCritical }.thenBy { it.currentQuantity })
    }
}

/**
 * Calculates subtotal, discount, GST/tax, grand total, and COGS for billing carts.
 */
class CalculateBillingTotalsUseCase @Inject constructor() {
    operator fun invoke(
        items: List<CartItem>,
        discountPercent: Double,
        taxPercent: Double
    ): BillingTotals {
        val subtotal = items.sumOf { it.unitPrice * it.quantity }
        val safeDiscountPct = discountPercent.coerceIn(0.0, 100.0)
        val discountAmount = subtotal * (safeDiscountPct / 100.0)
        val taxableAmount = (subtotal - discountAmount).coerceAtLeast(0.0)
        val safeTaxPct = taxPercent.coerceIn(0.0, 50.0)
        val taxAmount = taxableAmount * (safeTaxPct / 100.0)
        val grandTotal = taxableAmount + taxAmount
        val totalCogs = items.sumOf { it.unitCost * it.quantity }
        return BillingTotals(
            subtotal = round2(subtotal),
            discountAmount = round2(discountAmount),
            taxableAmount = round2(taxableAmount),
            taxAmount = round2(taxAmount),
            grandTotal = round2(grandTotal),
            totalCogs = round2(totalCogs)
        )
    }

    fun validateStock(items: List<CartItem>): String? {
        for (item in items) {
            if (item.quantity <= 0) return "Quantity for ${item.medicineName} must be at least 1."
            if (item.quantity > item.availableQuantity) {
                return "Only ${item.availableQuantity} unit(s) available for ${item.medicineName} (${item.batchNumber})."
            }
        }
        return null
    }

    private fun round2(v: Double): Double = kotlin.math.round(v * 100.0) / 100.0
}

/**
 * Uses the required formula: Gross Profit = Revenue - Cost of Goods Sold.
 */
class CalculateProfitMetricsUseCase @Inject constructor() {
    operator fun invoke(
        totalRevenue: Double,
        totalCogs: Double,
        invoiceCount: Int,
        inventoryValuation: Double,
        expiredStockValue: Double
    ): ProfitBreakdown {
        val grossProfit = totalRevenue - totalCogs
        val margin = if (totalRevenue > 0.0) (grossProfit / totalRevenue) * 100.0 else 0.0
        val avgInvoice = if (invoiceCount > 0) totalRevenue / invoiceCount else 0.0
        return ProfitBreakdown(
            totalRevenue = round2(totalRevenue),
            totalCogs = round2(totalCogs),
            grossProfit = round2(grossProfit),
            grossMarginPercent = round2(margin),
            invoiceCount = invoiceCount,
            averageInvoiceValue = round2(avgInvoice),
            inventoryValuation = round2(inventoryValuation),
            expiredStockValue = round2(expiredStockValue)
        )
    }

    private fun round2(v: Double): Double = kotlin.math.round(v * 100.0) / 100.0
}

/**
 * Validation helpers for auth, medicines, suppliers, and purchases.
 */
class ValidateAuthInputUseCase @Inject constructor() {
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateEmail(email: String): String? {
        return when {
            email.isBlank() -> "Email address is required"
            !emailRegex.matches(email.trim()) -> "Enter a valid email address"
            else -> null
        }
    }

    fun validatePassword(password: String): String? {
        return when {
            password.isBlank() -> "Password is required"
            password.length < 8 -> "Password must be at least 8 characters"
            !password.any { it.isDigit() } -> "Include at least one number"
            !password.any { it.isUpperCase() } -> "Include at least one uppercase letter"
            else -> null
        }
    }

    fun validateConfirmPassword(password: String, confirm: String): String? {
        return if (password != confirm) "Passwords do not match" else null
    }
}

class ValidateMedicineUseCase @Inject constructor() {
    fun validate(
        name: String,
        genericName: String,
        category: String,
        manufacturer: String,
        purchasePriceText: String,
        sellingPriceText: String,
        thresholdText: String,
        initialBatchNo: String? = null,
        initialQtyText: String? = null,
        initialExpiry: String? = null
    ): Map<String, String> {
        val errors = mutableMapOf<String, String>()
        if (name.isBlank()) errors["name"] = "Medicine name is required"
        if (genericName.isBlank()) errors["genericName"] = "Generic name is required"
        if (category.isBlank()) errors["category"] = "Category is required"
        if (manufacturer.isBlank()) errors["manufacturer"] = "Manufacturer is required"

        val buyPrice = purchasePriceText.toDoubleOrNull()
        val sellPrice = sellingPriceText.toDoubleOrNull()
        if (buyPrice == null || buyPrice <= 0) errors["purchasePrice"] = "Enter valid purchase price"
        if (sellPrice == null || sellPrice <= 0) errors["sellingPrice"] = "Enter valid selling price"
        if (buyPrice != null && sellPrice != null && sellPrice < buyPrice) {
            errors["sellingPrice"] = "Selling price should be ≥ purchase price"
        }

        val threshold = thresholdText.toIntOrNull()
        if (threshold == null || threshold < 0) errors["threshold"] = "Enter valid stock threshold"

        if (initialBatchNo != null && initialBatchNo.isBlank()) {
            errors["batchNumber"] = "Batch number is required"
        }
        if (initialQtyText != null) {
            val qty = initialQtyText.toIntOrNull()
            if (qty == null || qty < 0) errors["quantity"] = "Enter valid quantity"
        }
        if (initialExpiry != null && runCatching { LocalDate.parse(initialExpiry) }.isFailure) {
            errors["expiryDate"] = "Select a valid expiry date"
        }
        return errors
    }
}

class ValidateSupplierUseCase @Inject constructor() {
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validate(
        businessName: String,
        contactPerson: String,
        phone: String,
        email: String,
        city: String,
        state: String,
        leadTimeText: String
    ): Map<String, String> {
        val errors = mutableMapOf<String, String>()
        if (businessName.isBlank()) errors["businessName"] = "Business name is required"
        if (contactPerson.isBlank()) errors["contactPerson"] = "Contact person is required"
        if (phone.filter { it.isDigit() }.length < 7) errors["phone"] = "Enter a valid phone number"
        if (!emailRegex.matches(email.trim())) errors["email"] = "Enter a valid email address"
        if (city.isBlank()) errors["city"] = "City is required"
        if (state.isBlank()) errors["state"] = "State is required"
        val leadTime = leadTimeText.toIntOrNull()
        if (leadTime == null || leadTime < 0) errors["leadTime"] = "Enter lead time in days"
        return errors
    }
}
