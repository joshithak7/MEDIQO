package com.example.mediqo.domain.repository

import com.example.mediqo.domain.model.AnalyticsSummary
import com.example.mediqo.domain.model.AppNotification
import com.example.mediqo.domain.model.AppSettings
import com.example.mediqo.domain.model.AuthSession
import com.example.mediqo.domain.model.CartItem
import com.example.mediqo.domain.model.DashboardSummary
import com.example.mediqo.domain.model.ExpiryStatus
import com.example.mediqo.domain.model.ExtractedMedicineItem
import com.example.mediqo.domain.model.Medicine
import com.example.mediqo.domain.model.MedicineBatch
import com.example.mediqo.domain.model.MedicineWithBatches
import com.example.mediqo.domain.model.PaymentMethod
import com.example.mediqo.domain.model.Pharmacist
import com.example.mediqo.domain.model.PharmacyProfile
import com.example.mediqo.domain.model.Prescription
import com.example.mediqo.domain.model.PrescriptionStatus
import com.example.mediqo.domain.model.Purchase
import com.example.mediqo.domain.model.PurchaseItem
import com.example.mediqo.domain.model.PurchaseWithItems
import com.example.mediqo.domain.model.ReorderSuggestion
import com.example.mediqo.domain.model.Sale
import com.example.mediqo.domain.model.SaleWithItems
import com.example.mediqo.domain.model.StockAlert
import com.example.mediqo.domain.model.StockMovement
import com.example.mediqo.domain.model.Supplier
import com.example.mediqo.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentSession: Flow<AuthSession?>
    suspend fun hasRegisteredAccounts(): Boolean
    suspend fun login(email: String, password: String): Result<AuthSession>
    suspend fun register(
        fullName: String,
        email: String,
        phone: String,
        licenseNumber: String,
        password: String,
        role: UserRole
    ): Result<AuthSession>
    suspend fun initializeLocalDemoSession(displayName: String, email: String): Result<AuthSession>
    suspend fun requestPasswordReset(email: String): Result<String>
    suspend fun resetPassword(email: String, verificationCode: String, newPassword: String): Result<Unit>
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit>
    suspend fun logout()
    fun observeTeamMembers(): Flow<List<Pharmacist>>
    suspend fun updateMemberRole(pharmacistId: Long, role: UserRole, isActive: Boolean): Result<Unit>
}

interface DashboardRepository {
    fun observeDashboardSummary(): Flow<DashboardSummary>
    fun observeNotifications(): Flow<List<AppNotification>>
    suspend fun markNotificationRead(id: Long)
    suspend fun markAllNotificationsRead()
    suspend fun clearReadNotifications()
}

interface PrescriptionRepository {
    fun observePrescriptions(): Flow<List<Prescription>>
    suspend fun getPrescription(id: Long): Prescription?
    suspend fun createPrescriptionDraft(
        patientName: String,
        doctorName: String,
        fileUri: String,
        fileType: String,
        rawOcrText: String,
        extractedItems: List<ExtractedMedicineItem>
    ): Result<Long>
    suspend fun updatePrescriptionReview(
        id: Long,
        patientName: String,
        doctorName: String,
        items: List<ExtractedMedicineItem>,
        notes: String
    ): Result<Unit>
    suspend fun verifyPrescription(id: Long, verifiedBy: String, notes: String): Result<Unit>
    suspend fun rejectPrescription(id: Long, notes: String): Result<Unit>
    suspend fun deletePrescription(id: Long): Result<Unit>
}

interface InventoryRepository {
    fun observeMedicinesWithBatches(): Flow<List<MedicineWithBatches>>
    fun observeMedicineWithBatches(medicineId: Long): Flow<MedicineWithBatches?>
    fun observeBatchesByMedicine(medicineId: Long): Flow<List<MedicineBatch>>
    fun observeAllBatches(): Flow<List<MedicineBatch>>
    fun observeStockMovements(medicineId: Long? = null): Flow<List<StockMovement>>
    suspend fun getMedicine(id: Long): Medicine?
    suspend fun getBatch(batchId: Long): MedicineBatch?
    suspend fun addMedicineWithBatch(
        medicine: Medicine,
        batchNumber: String,
        expiryDate: String,
        quantity: Int
    ): Result<Long>
    suspend fun updateMedicine(medicine: Medicine): Result<Unit>
    suspend fun adjustBatchStock(batchId: Long, newQuantity: Int, reason: String): Result<Unit>
    suspend fun addBatchToMedicine(batch: MedicineBatch): Result<Long>
    suspend fun quarantineBatch(batchId: Long, quarantined: Boolean): Result<Unit>
    suspend fun deleteMedicine(medicineId: Long): Result<Unit>
    suspend fun updateThreshold(medicineId: Long, newThreshold: Int): Result<Unit>
    fun observeCategories(): Flow<List<String>>
}

interface ExpiryRepository {
    fun observeAllBatchesWithStatus(): Flow<List<Pair<MedicineBatch, ExpiryStatus>>>
    fun observeExpiredBatches(): Flow<List<MedicineBatch>>
    fun observeExpiringWithinDays(days: Int): Flow<List<Pair<MedicineBatch, Long>>>
    suspend fun runExpiryScanAndGenerateAlerts(): Int
}

interface LowStockRepository {
    fun observeReorderSuggestions(): Flow<List<ReorderSuggestion>>
    fun observeStockAlerts(): Flow<List<StockAlert>>
    suspend fun resolveAlert(alertId: Long)
    suspend fun runLowStockScanAndGenerateAlerts(): Int
}

interface SupplierRepository {
    fun observeSuppliers(): Flow<List<Supplier>>
    fun observeSupplier(id: Long): Flow<Supplier?>
    suspend fun addSupplier(supplier: Supplier): Result<Long>
    suspend fun updateSupplier(supplier: Supplier): Result<Unit>
    suspend fun deleteSupplier(id: Long): Result<Unit>
    fun observeSupplierPurchases(supplierId: Long): Flow<List<Purchase>>
}

interface PurchaseRepository {
    fun observePurchases(): Flow<List<Purchase>>
    suspend fun getPurchaseWithItems(purchaseId: Long): PurchaseWithItems?
    suspend fun createAndConfirmPurchase(
        supplierId: Long,
        purchaseDate: String,
        items: List<PurchaseItem>,
        taxPercent: Double,
        discountAmount: Double,
        notes: String,
        confirmImmediately: Boolean
    ): Result<Long>
    suspend fun confirmDraftPurchase(purchaseId: Long): Result<Unit>
    suspend fun cancelPurchase(purchaseId: Long): Result<Unit>
}

interface BillingRepository {
    fun observeSales(): Flow<List<Sale>>
    suspend fun getSaleWithItems(saleId: Long): SaleWithItems?
    suspend fun completeSale(
        customerName: String,
        customerPhone: String,
        cartItems: List<CartItem>,
        discountPercent: Double,
        taxPercent: Double,
        paymentMethod: PaymentMethod,
        createdBy: String
    ): Result<SaleWithItems>
}

interface AnalyticsRepository {
    fun observeAnalyticsSummary(): Flow<AnalyticsSummary>
}

interface SettingsRepository {
    val settingsFlow: Flow<AppSettings>
    val pharmacyProfileFlow: Flow<PharmacyProfile>
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings)
    suspend fun updatePharmacyProfile(profile: PharmacyProfile)
}
