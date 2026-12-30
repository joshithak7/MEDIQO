package com.example.mediqo

import com.example.mediqo.data.util.PrescriptionOcrParser
import com.example.mediqo.domain.model.CartItem
import com.example.mediqo.domain.model.ExpiryStatus
import com.example.mediqo.domain.model.Medicine
import com.example.mediqo.domain.model.MedicineBatch
import com.example.mediqo.domain.usecase.CalculateBillingTotalsUseCase
import com.example.mediqo.domain.usecase.CalculateExpiryStatusUseCase
import com.example.mediqo.domain.usecase.CalculateProfitMetricsUseCase
import com.example.mediqo.domain.usecase.CalculateReorderSuggestionsUseCase
import com.example.mediqo.domain.usecase.ValidateAuthInputUseCase
import com.example.mediqo.domain.usecase.ValidateMedicineUseCase
import com.example.mediqo.domain.usecase.ValidateSupplierUseCase
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class MediQOBusinessLogicTest {

    private val today = LocalDate.of(2026, 12, 29)
    private val expiryUseCase = CalculateExpiryStatusUseCase()
    private val reorderUseCase = CalculateReorderSuggestionsUseCase(expiryUseCase)
    private val billingUseCase = CalculateBillingTotalsUseCase()
    private val profitUseCase = CalculateProfitMetricsUseCase()
    private val authValidator = ValidateAuthInputUseCase()
    private val medicineValidator = ValidateMedicineUseCase()
    private val supplierValidator = ValidateSupplierUseCase()

    @Test
    fun authValidator_validatesEmailAndPasswordStrength() {
        assertThat(authValidator.validateEmail("bad-email")).isNotNull()
        assertThat(authValidator.validateEmail("pharmacist@mediqo.com")).isNull()
        assertThat(authValidator.validatePassword("short")).isNotNull()
        assertThat(authValidator.validatePassword("lowercase123")).isNotNull()
        assertThat(authValidator.validatePassword("NoDigitsHere")).isNotNull()
        assertThat(authValidator.validatePassword("StrongPass1")).isNull()
        assertThat(authValidator.validateConfirmPassword("StrongPass1", "Mismatch1")).isNotNull()
        assertThat(authValidator.validateConfirmPassword("StrongPass1", "StrongPass1")).isNull()
    }

    @Test
    fun expiryClassification_usesActualDateBuckets() {
        assertThat(expiryUseCase.classify(today.minusDays(1).toString(), today)).isEqualTo(ExpiryStatus.EXPIRED)
        assertThat(expiryUseCase.classify(today.plusDays(15).toString(), today)).isEqualTo(ExpiryStatus.NEAR_30)
        assertThat(expiryUseCase.classify(today.plusDays(45).toString(), today)).isEqualTo(ExpiryStatus.NEAR_60)
        assertThat(expiryUseCase.classify(today.plusDays(75).toString(), today)).isEqualTo(ExpiryStatus.NEAR_90)
        assertThat(expiryUseCase.classify(today.plusDays(180).toString(), today)).isEqualTo(ExpiryStatus.SAFE)
    }

    @Test
    fun reorderSuggestions_excludesExpiredBatchesFromSaleableStock() {
        val med = Medicine(
            id = 1, name = "Amoxicillin 500mg", genericName = "Amoxicillin",
            category = "Antibiotic", manufacturer = "Zenith", supplierId = 10,
            minStockThreshold = 30, purchasePrice = 50.0, sellingPrice = 85.0
        )
        val batches = listOf(
            MedicineBatch(id = 1, medicineId = 1, batchNumber = "OLD", expiryDate = today.minusDays(5).toString(), quantity = 50, purchasePrice = 50.0, sellingPrice = 85.0),
            MedicineBatch(id = 2, medicineId = 1, batchNumber = "NEW", expiryDate = today.plusDays(200).toString(), quantity = 8, purchasePrice = 50.0, sellingPrice = 85.0)
        )
        val suggestions = reorderUseCase(
            medicines = listOf(med),
            batchesByMedicineId = mapOf(1L to batches),
            supplierNamesById = mapOf(10L to "Helix Pharma"),
            today = today
        )
        assertThat(suggestions).hasSize(1)
        assertThat(suggestions[0].currentQuantity).isEqualTo(8)
        assertThat(suggestions[0].isCritical).isTrue()
        assertThat(suggestions[0].suggestedOrderQuantity).isGreaterThan(0)
        assertThat(suggestions[0].preferredSupplierName).isEqualTo("Helix Pharma")
    }

    @Test
    fun billingTotals_computesDiscountTaxAndCogsCorrectly() {
        val items = listOf(
            CartItem(1, "Paracetamol", 10, "PCM-1", 50, 2, 100.0, 60.0, 12.0),
            CartItem(2, "Cetirizine", 11, "CET-1", 40, 3, 50.0, 25.0, 12.0)
        )
        val totals = billingUseCase(items, discountPercent = 10.0, taxPercent = 12.0)
        assertThat(totals.subtotal).isWithin(0.01).of(350.0)
        assertThat(totals.discountAmount).isWithin(0.01).of(35.0)
        assertThat(totals.taxableAmount).isWithin(0.01).of(315.0)
        assertThat(totals.taxAmount).isWithin(0.01).of(37.8)
        assertThat(totals.grandTotal).isWithin(0.01).of(352.8)
        assertThat(totals.totalCogs).isWithin(0.01).of(195.0)
    }

    @Test
    fun billingStockValidation_blocksExceedingAvailableStock() {
        val items = listOf(CartItem(1, "Vitamin D3", 99, "VD3-1", 4, 6, 125.0, 68.0, 12.0))
        assertThat(billingUseCase.validateStock(items)).contains("Only 4 unit(s) available")
    }

    @Test
    fun profitMetrics_followsGrossProfitFormula() {
        val result = profitUseCase(
            totalRevenue = 10000.0,
            totalCogs = 6200.0,
            invoiceCount = 20,
            inventoryValuation = 45000.0,
            expiredStockValue = 1200.0
        )
        assertThat(result.grossProfit).isWithin(0.01).of(3800.0)
        assertThat(result.grossMarginPercent).isWithin(0.01).of(38.0)
        assertThat(result.averageInvoiceValue).isWithin(0.01).of(500.0)
    }

    @Test
    fun medicineAndSupplierValidators_catchInvalidInputs() {
        val medErrs = medicineValidator.validate("", "Gen", "Cat", "Mfg", "100", "80", "-1", "", "-5", "not-a-date")
        assertThat(medErrs).containsKey("name")
        assertThat(medErrs).containsKey("sellingPrice")
        assertThat(medErrs).containsKey("threshold")
        assertThat(medErrs).containsKey("batchNumber")
        assertThat(medErrs).containsKey("quantity")
        assertThat(medErrs).containsKey("expiryDate")

        val supErrs = supplierValidator.validate("Apex", "Raj", "123", "bad", "City", "State", "-2")
        assertThat(supErrs).containsKey("phone")
        assertThat(supErrs).containsKey("email")
        assertThat(supErrs).containsKey("leadTime")
    }

    @Test
    fun ocrParser_extractsSyntheticPrescriptionLines() {
        val sample = """
            Rx
            Dr. Demo Physician
            1. Tab Paracetamol 500mg - 1-0-1 x 5 days
            2. Cap Amoxicillin 500mg - 1-1-1 x 5 days
        """.trimIndent()
        val parsed = PrescriptionOcrParser.parse(sample)
        assertThat(parsed).hasSize(2)
        assertThat(parsed[0].name).contains("Paracetamol")
        assertThat(parsed[0].dosage).isEqualTo("500mg")
        assertThat(parsed[0].frequency).isEqualTo("1-0-1")
    }
}
