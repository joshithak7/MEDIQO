package com.example.mediqo.data.repository

import androidx.room.withTransaction
import com.example.mediqo.data.local.MediQODatabase
import com.example.mediqo.data.local.entity.MedicineBatchEntity
import com.example.mediqo.data.local.entity.NotificationEntity
import com.example.mediqo.data.local.entity.PrescriptionEntity
import com.example.mediqo.data.local.entity.PurchaseEntity
import com.example.mediqo.data.local.entity.PurchaseItemEntity
import com.example.mediqo.data.local.entity.SaleEntity
import com.example.mediqo.data.local.entity.SaleItemEntity
import com.example.mediqo.data.local.entity.StockAlertEntity
import com.example.mediqo.data.local.entity.StockMovementEntity
import com.example.mediqo.data.mapper.toDomain
import com.example.mediqo.data.mapper.toEntity
import com.example.mediqo.domain.model.AlertSeverity
import com.example.mediqo.domain.model.AnalyticsSummary
import com.example.mediqo.domain.model.AppNotification
import com.example.mediqo.domain.model.CartItem
import com.example.mediqo.domain.model.CategorySalesMetric
import com.example.mediqo.domain.model.DashboardSummary
import com.example.mediqo.domain.model.ExpiryStatus
import com.example.mediqo.domain.model.ExtractedMedicineItem
import com.example.mediqo.domain.model.Medicine
import com.example.mediqo.domain.model.MedicineBatch
import com.example.mediqo.domain.model.MedicineSalesMetric
import com.example.mediqo.domain.model.MedicineWithBatches
import com.example.mediqo.domain.model.PaymentMethod
import com.example.mediqo.domain.model.Prescription
import com.example.mediqo.domain.model.PrescriptionStatus
import com.example.mediqo.domain.model.Purchase
import com.example.mediqo.domain.model.PurchaseItem
import com.example.mediqo.domain.model.PurchaseStatus
import com.example.mediqo.domain.model.PurchaseWithItems
import com.example.mediqo.domain.model.ReorderSuggestion
import com.example.mediqo.domain.model.Sale
import com.example.mediqo.domain.model.SaleWithItems
import com.example.mediqo.domain.model.SalesPoint
import com.example.mediqo.domain.model.StockAlert
import com.example.mediqo.domain.model.StockMovement
import com.example.mediqo.domain.model.Supplier
import com.example.mediqo.domain.repository.AnalyticsRepository
import com.example.mediqo.domain.repository.BillingRepository
import com.example.mediqo.domain.repository.DashboardRepository
import com.example.mediqo.domain.repository.ExpiryRepository
import com.example.mediqo.domain.repository.InventoryRepository
import com.example.mediqo.domain.repository.LowStockRepository
import com.example.mediqo.domain.repository.PrescriptionRepository
import com.example.mediqo.domain.repository.PurchaseRepository
import com.example.mediqo.domain.repository.SupplierRepository
import com.example.mediqo.domain.usecase.CalculateBillingTotalsUseCase
import com.example.mediqo.domain.usecase.CalculateExpiryStatusUseCase
import com.example.mediqo.domain.usecase.CalculateProfitMetricsUseCase
import com.example.mediqo.domain.usecase.CalculateReorderSuggestionsUseCase
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DashboardRepositoryImpl @Inject constructor(
    private val db: MediQODatabase,
    private val expiryUseCase: CalculateExpiryStatusUseCase
) : DashboardRepository {
    override fun observeDashboardSummary(): Flow<DashboardSummary> {
        val coreFlow = combine(
            db.saleDao().observeAll(),
            db.purchaseDao().observeAll(),
            db.medicineDao().observeAll(),
            db.medicineBatchDao().observeAll(),
            db.notificationDao().observeUnreadCount()
        ) { sales, purchases, medicines, batches, unread ->
            Quintuple(sales, purchases, medicines, batches, unread)
        }
        return combine(coreFlow, db.prescriptionDao().observePendingCount()) { data, pendingRx ->
            val today = LocalDate.now()
            val todayIso = today.toString()
            val weekAgo = today.minusDays(6)
            val monthAgo = today.minusDays(29)

            val todaySalesList = data.a.filter { it.saleDate == todayIso }
            val weeklySalesList = data.a.filter {
                runCatching { !LocalDate.parse(it.saleDate).isBefore(weekAgo) }.getOrDefault(false)
            }
            val monthlySalesList = data.a.filter {
                runCatching { !LocalDate.parse(it.saleDate).isBefore(monthAgo) }.getOrDefault(false)
            }

            val batchesByMed = data.d.groupBy { it.medicineId }
            var totalInventoryVal = 0.0
            var lowStockCount = 0
            var criticalCount = 0
            var expiredBatchCount = 0
            var expiringSoonCount = 0

            data.d.forEach { b ->
                val status = expiryUseCase.classify(b.expiryDate, today)
                if (status == ExpiryStatus.EXPIRED && b.quantity > 0) {
                    expiredBatchCount++
                } else {
                    if (status == ExpiryStatus.NEAR_30 || status == ExpiryStatus.NEAR_60) {
                        if (b.quantity > 0) expiringSoonCount++
                    }
                    if (!b.isQuarantined && b.quantity > 0) {
                        totalInventoryVal += b.quantity * b.purchasePrice
                    }
                }
            }

            data.c.forEach { med ->
                val medBatches = batchesByMed[med.id].orEmpty()
                val saleableQty = medBatches
                    .filter { !it.isQuarantined && expiryUseCase.classify(it.expiryDate, today) != ExpiryStatus.EXPIRED }
                    .sumOf { it.quantity }
                if (saleableQty <= med.minStockThreshold) {
                    lowStockCount++
                    if (saleableQty == 0 || saleableQty <= (med.minStockThreshold * 0.4).toInt()) {
                        criticalCount++
                    }
                }
            }

            val labelFmt = DateTimeFormatter.ofPattern("EEE")
            val trend = (6L downTo 0L).map { offset ->
                val d = today.minusDays(offset)
                val daySales = data.a.filter { it.saleDate == d.toString() }
                SalesPoint(
                    label = d.format(labelFmt),
                    revenue = daySales.sumOf { it.totalAmount },
                    cogs = daySales.sumOf { it.totalCogs },
                    invoiceCount = daySales.size
                )
            }

            DashboardSummary(
                todaySales = todaySalesList.sumOf { it.totalAmount },
                weeklyRevenue = weeklySalesList.sumOf { it.totalAmount },
                monthlyRevenue = monthlySalesList.sumOf { it.totalAmount },
                todayInvoices = todaySalesList.size,
                activeMedicines = data.c.size,
                totalInventoryValue = totalInventoryVal,
                lowStockCount = lowStockCount,
                criticalStockCount = criticalCount,
                expiredBatchCount = expiredBatchCount,
                expiringSoonCount = expiringSoonCount,
                unreadNotifications = data.e,
                pendingPrescriptions = pendingRx,
                weeklySalesTrend = trend,
                recentSales = data.a.take(6).map { it.toDomain() },
                recentPurchases = data.b.take(5).map { it.toDomain() }
            )
        }
    }

    override fun observeNotifications(): Flow<List<AppNotification>> =
        db.notificationDao().observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun markNotificationRead(id: Long) = db.notificationDao().markRead(id)
    override suspend fun markAllNotificationsRead() = db.notificationDao().markAllRead()
    override suspend fun clearReadNotifications() = db.notificationDao().deleteRead()
}

private data class Quintuple<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

@Singleton
class PrescriptionRepositoryImpl @Inject constructor(
    private val db: MediQODatabase,
    private val gson: Gson
) : PrescriptionRepository {
    override fun observePrescriptions(): Flow<List<Prescription>> =
        db.prescriptionDao().observeAll().map { list -> list.map { it.toDomain(gson) } }

    override suspend fun getPrescription(id: Long): Prescription? =
        db.prescriptionDao().getById(id)?.toDomain(gson)

    override suspend fun createPrescriptionDraft(
        patientName: String,
        doctorName: String,
        fileUri: String,
        fileType: String,
        rawOcrText: String,
        extractedItems: List<ExtractedMedicineItem>
    ): Result<Long> = runCatching {
        val code = "RX-${System.currentTimeMillis().toString().takeLast(6)}"
        val id = db.prescriptionDao().insert(
            PrescriptionEntity(
                prescriptionCode = code,
                patientName = patientName.trim().ifBlank { "Walk-in Patient" },
                doctorName = doctorName.trim().ifBlank { "Pending Entry" },
                fileUri = fileUri,
                fileType = fileType,
                rawOcrText = rawOcrText,
                extractedItemsJson = gson.toJson(extractedItems),
                status = PrescriptionStatus.PENDING_REVIEW.name
            )
        )
        db.notificationDao().insert(
            NotificationEntity(
                title = "Prescription $code Ready",
                message = "Review OCR extraction and verify before dispensing.",
                type = "PRESCRIPTION",
                targetRoute = "prescription/review/$id"
            )
        )
        id
    }

    override suspend fun updatePrescriptionReview(
        id: Long,
        patientName: String,
        doctorName: String,
        items: List<ExtractedMedicineItem>,
        notes: String
    ): Result<Unit> = runCatching {
        val current = db.prescriptionDao().getById(id) ?: throw IllegalStateException("Prescription not found")
        db.prescriptionDao().update(
            current.copy(
                patientName = patientName.trim(),
                doctorName = doctorName.trim(),
                extractedItemsJson = gson.toJson(items),
                pharmacistNotes = notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun verifyPrescription(id: Long, verifiedBy: String, notes: String): Result<Unit> = runCatching {
        val current = db.prescriptionDao().getById(id) ?: throw IllegalStateException("Prescription not found")
        val now = System.currentTimeMillis()
        db.prescriptionDao().update(
            current.copy(
                status = PrescriptionStatus.VERIFIED.name,
                verifiedBy = verifiedBy,
                verifiedAt = now,
                pharmacistNotes = notes.trim(),
                updatedAt = now
            )
        )
    }

    override suspend fun rejectPrescription(id: Long, notes: String): Result<Unit> = runCatching {
        val current = db.prescriptionDao().getById(id) ?: throw IllegalStateException("Prescription not found")
        db.prescriptionDao().update(
            current.copy(
                status = PrescriptionStatus.REJECTED.name,
                pharmacistNotes = notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deletePrescription(id: Long): Result<Unit> = runCatching {
        db.prescriptionDao().deleteById(id)
    }
}

@Singleton
class InventoryRepositoryImpl @Inject constructor(
    private val db: MediQODatabase,
    private val expiryUseCase: CalculateExpiryStatusUseCase
) : InventoryRepository {

    override fun observeMedicinesWithBatches(): Flow<List<MedicineWithBatches>> {
        return combine(
            db.medicineDao().observeAll(),
            db.medicineBatchDao().observeAll(),
            db.supplierDao().observeAll()
        ) { medicines, batches, suppliers ->
            val supplierNames = suppliers.associate { it.id to it.businessName }
            val batchesByMed = batches.groupBy { it.medicineId }
            val today = LocalDate.now()

            medicines.map { medEntity ->
                val medBatches = batchesByMed[medEntity.id].orEmpty()
                    .map { it.toDomain(medEntity.name, medEntity.category) }
                    .sortedBy { it.expiryDate }
                val saleable = medBatches.filter { expiryUseCase.isSaleable(it, today) }
                val saleableQty = saleable.sumOf { it.quantity }
                val expiredQty = medBatches
                    .filter { expiryUseCase.classify(it.expiryDate, today) == ExpiryStatus.EXPIRED }
                    .sumOf { it.quantity }
                val earliest = saleable.firstOrNull()?.expiryDate ?: medBatches.firstOrNull()?.expiryDate
                val worstStatus = earliest?.let { expiryUseCase.classify(it, today) } ?: ExpiryStatus.SAFE
                val isLow = saleableQty <= medEntity.minStockThreshold
                val isCritical = saleableQty == 0 || saleableQty <= (medEntity.minStockThreshold * 0.4).toInt()
                MedicineWithBatches(
                    medicine = medEntity.toDomain(medEntity.supplierId?.let { supplierNames[it] }.orEmpty()),
                    batches = medBatches,
                    saleableQuantity = saleableQty,
                    expiredQuantity = expiredQty,
                    earliestExpiryDate = earliest,
                    expiryStatus = worstStatus,
                    isLowStock = isLow,
                    isCriticalStock = isCritical
                )
            }
        }
    }

    override fun observeMedicineWithBatches(medicineId: Long): Flow<MedicineWithBatches?> =
        observeMedicinesWithBatches().map { list -> list.firstOrNull { it.medicine.id == medicineId } }

    override fun observeBatchesByMedicine(medicineId: Long): Flow<List<MedicineBatch>> =
        combine(db.medicineBatchDao().observeByMedicine(medicineId), db.medicineDao().observeById(medicineId)) { batches, med ->
            batches.map { it.toDomain(med?.name.orEmpty(), med?.category.orEmpty()) }
        }

    override fun observeAllBatches(): Flow<List<MedicineBatch>> =
        combine(db.medicineBatchDao().observeAll(), db.medicineDao().observeAll()) { batches, meds ->
            val medMap = meds.associateBy { it.id }
            batches.map { b ->
                val med = medMap[b.medicineId]
                b.toDomain(med?.name ?: "Unknown", med?.category.orEmpty())
            }
        }

    override fun observeStockMovements(medicineId: Long?): Flow<List<StockMovement>> {
        val source = if (medicineId != null) {
            db.stockMovementDao().observeByMedicine(medicineId)
        } else {
            db.stockMovementDao().observeAll()
        }
        return source.map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getMedicine(id: Long): Medicine? = db.medicineDao().getById(id)?.toDomain()

    override suspend fun getBatch(batchId: Long): MedicineBatch? {
        val batch = db.medicineBatchDao().getById(batchId) ?: return null
        val med = db.medicineDao().getById(batch.medicineId)
        return batch.toDomain(med?.name.orEmpty(), med?.category.orEmpty())
    }

    override suspend fun addMedicineWithBatch(
        medicine: Medicine,
        batchNumber: String,
        expiryDate: String,
        quantity: Int
    ): Result<Long> = runCatching {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val medId = db.medicineDao().insert(medicine.copy(createdAt = now, updatedAt = now).toEntity())
            val batchId = db.medicineBatchDao().insert(
                MedicineBatchEntity(
                    medicineId = medId,
                    batchNumber = batchNumber.trim().uppercase(),
                    expiryDate = expiryDate,
                    quantity = quantity,
                    purchasePrice = medicine.purchasePrice,
                    sellingPrice = medicine.sellingPrice,
                    supplierId = medicine.supplierId,
                    createdAt = now,
                    updatedAt = now
                )
            )
            if (quantity > 0) {
                db.stockMovementDao().insert(
                    StockMovementEntity(
                        medicineId = medId,
                        medicineName = medicine.name,
                        batchId = batchId,
                        batchNumber = batchNumber.trim().uppercase(),
                        movementType = "PURCHASE_IN",
                        quantityChange = quantity,
                        referenceType = "INITIAL_STOCK",
                        referenceId = "NEW-$medId",
                        notes = "Initial batch added",
                        createdAt = now
                    )
                )
            }
            medId
        }
    }

    override suspend fun updateMedicine(medicine: Medicine): Result<Unit> = runCatching {
        db.medicineDao().update(medicine.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun adjustBatchStock(batchId: Long, newQuantity: Int, reason: String): Result<Unit> = runCatching {
        require(newQuantity >= 0) { "Stock quantity cannot be negative" }
        db.withTransaction {
            val batch = db.medicineBatchDao().getById(batchId) ?: throw IllegalStateException("Batch not found")
            val med = db.medicineDao().getById(batch.medicineId)
            val delta = newQuantity - batch.quantity
            val now = System.currentTimeMillis()
            db.medicineBatchDao().updateQuantity(batchId, newQuantity, now)
            if (delta != 0) {
                db.stockMovementDao().insert(
                    StockMovementEntity(
                        medicineId = batch.medicineId,
                        medicineName = med?.name.orEmpty(),
                        batchId = batch.id,
                        batchNumber = batch.batchNumber,
                        movementType = "MANUAL_ADJUSTMENT",
                        quantityChange = delta,
                        referenceType = "ADJUSTMENT",
                        referenceId = batch.batchNumber,
                        notes = reason.ifBlank { "Manual stock update" },
                        createdAt = now
                    )
                )
            }
        }
    }

    override suspend fun addBatchToMedicine(batch: MedicineBatch): Result<Long> = runCatching {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val id = db.medicineBatchDao().insert(batch.copy(batchNumber = batch.batchNumber.trim().uppercase(), createdAt = now, updatedAt = now).toEntity())
            val med = db.medicineDao().getById(batch.medicineId)
            db.stockMovementDao().insert(
                StockMovementEntity(
                    medicineId = batch.medicineId,
                    medicineName = med?.name.orEmpty(),
                    batchId = id,
                    batchNumber = batch.batchNumber.trim().uppercase(),
                    movementType = "PURCHASE_IN",
                    quantityChange = batch.quantity,
                    referenceType = "BATCH_ADD",
                    referenceId = batch.batchNumber,
                    notes = "Added new batch",
                    createdAt = now
                )
            )
            id
        }
    }

    override suspend fun quarantineBatch(batchId: Long, quarantined: Boolean): Result<Unit> = runCatching {
        val batch = db.medicineBatchDao().getById(batchId) ?: throw IllegalStateException("Batch not found")
        val med = db.medicineDao().getById(batch.medicineId)
        val now = System.currentTimeMillis()
        db.medicineBatchDao().setQuarantined(batchId, quarantined, now)
        if (quarantined) {
            db.stockMovementDao().insert(
                StockMovementEntity(
                    medicineId = batch.medicineId,
                    medicineName = med?.name.orEmpty(),
                    batchId = batchId,
                    batchNumber = batch.batchNumber,
                    movementType = "EXPIRED_WRITE_OFF",
                    quantityChange = 0,
                    referenceType = "EXPIRY",
                    referenceId = batch.batchNumber,
                    notes = "Batch quarantined from saleable stock",
                    createdAt = now
                )
            )
        }
    }

    override suspend fun deleteMedicine(medicineId: Long): Result<Unit> = runCatching {
        db.medicineDao().deleteById(medicineId)
    }

    override suspend fun updateThreshold(medicineId: Long, newThreshold: Int): Result<Unit> = runCatching {
        require(newThreshold >= 0) { "Threshold must be non-negative" }
        db.medicineDao().updateThreshold(medicineId, newThreshold, System.currentTimeMillis())
    }

    override fun observeCategories(): Flow<List<String>> = db.medicineDao().observeCategories()
}

@Singleton
class ExpiryRepositoryImpl @Inject constructor(
    private val db: MediQODatabase,
    private val expiryUseCase: CalculateExpiryStatusUseCase
) : ExpiryRepository {

    override fun observeAllBatchesWithStatus(): Flow<List<Pair<MedicineBatch, ExpiryStatus>>> {
        return combine(db.medicineBatchDao().observeAll(), db.medicineDao().observeAll()) { batches, meds ->
            val medMap = meds.associateBy { it.id }
            val today = LocalDate.now()
            batches.map { b ->
                val med = medMap[b.medicineId]
                val domain = b.toDomain(med?.name ?: "Unknown", med?.category.orEmpty())
                domain to expiryUseCase.classify(domain.expiryDate, today)
            }
        }
    }

    override fun observeExpiredBatches(): Flow<List<MedicineBatch>> =
        observeAllBatchesWithStatus().map { list ->
            list.filter { it.second == ExpiryStatus.EXPIRED }.map { it.first }
        }

    override fun observeExpiringWithinDays(days: Int): Flow<List<Pair<MedicineBatch, Long>>> =
        combine(db.medicineBatchDao().observeAll(), db.medicineDao().observeAll()) { batches, meds ->
            val medMap = meds.associateBy { it.id }
            val today = LocalDate.now()
            batches.mapNotNull { b ->
                val daysLeft = expiryUseCase.daysUntilExpiry(b.expiryDate, today)
                if (daysLeft in 0..days.toLong() && b.quantity > 0) {
                    val med = medMap[b.medicineId]
                    b.toDomain(med?.name ?: "Unknown", med?.category.orEmpty()) to daysLeft
                } else {
                    null
                }
            }.sortedBy { it.second }
        }

    override suspend fun runExpiryScanAndGenerateAlerts(): Int {
        val today = LocalDate.now()
        val meds = db.medicineDao().getAll().associateBy { it.id }
        val batches = db.medicineBatchDao().getAll()
        var created = 0
        for (b in batches) {
            if (b.quantity <= 0) continue
            val daysLeft = expiryUseCase.daysUntilExpiry(b.expiryDate, today)
            val severity = when {
                daysLeft < 0 -> AlertSeverity.EXPIRY_URGENT
                daysLeft <= 30 -> AlertSeverity.EXPIRY_URGENT
                daysLeft <= 90 -> AlertSeverity.EXPIRY_UPCOMING
                else -> null
            } ?: continue
            if (db.stockAlertDao().countActive(b.medicineId, b.id, severity.name) == 0) {
                val medName = meds[b.medicineId]?.name ?: "Medicine"
                val msg = if (daysLeft < 0) {
                    "Batch ${b.batchNumber} expired ${-daysLeft} day(s) ago (${b.quantity} units isolated)."
                } else {
                    "Batch ${b.batchNumber} expires in $daysLeft day(s)."
                }
                db.stockAlertDao().insert(
                    StockAlertEntity(
                        medicineId = b.medicineId,
                        medicineName = medName,
                        batchId = b.id,
                        batchNumber = b.batchNumber,
                        severity = severity.name,
                        currentStock = b.quantity,
                        threshold = 30,
                        message = msg
                    )
                )
                created++
            }
        }
        return created
    }
}

@Singleton
class LowStockRepositoryImpl @Inject constructor(
    private val db: MediQODatabase,
    private val reorderUseCase: CalculateReorderSuggestionsUseCase
) : LowStockRepository {
    override fun observeReorderSuggestions(): Flow<List<ReorderSuggestion>> {
        return combine(
            db.medicineDao().observeAll(),
            db.medicineBatchDao().observeAll(),
            db.supplierDao().observeAll()
        ) { meds, batches, suppliers ->
            val medDomains = meds.map { it.toDomain() }
            val batchDomainsByMed = batches.map { it.toDomain() }.groupBy { it.medicineId }
            val supplierMap = suppliers.associate { it.id to it.businessName }
            reorderUseCase(medDomains, batchDomainsByMed, supplierMap, LocalDate.now())
        }
    }

    override fun observeStockAlerts(): Flow<List<StockAlert>> =
        db.stockAlertDao().observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun resolveAlert(alertId: Long) = db.stockAlertDao().resolve(alertId)

    override suspend fun runLowStockScanAndGenerateAlerts(): Int {
        val meds = db.medicineDao().getAll().map { it.toDomain() }
        val batches = db.medicineBatchDao().getAll().map { it.toDomain() }.groupBy { it.medicineId }
        val suppliers = db.supplierDao().getAll().associate { it.id to it.businessName }
        val suggestions = reorderUseCase(meds, batches, suppliers, LocalDate.now())
        var created = 0
        for (s in suggestions) {
            val severity = if (s.isCritical) AlertSeverity.CRITICAL else AlertSeverity.LOW
            if (db.stockAlertDao().countActive(s.medicineId, null, severity.name) == 0) {
                db.stockAlertDao().insert(
                    StockAlertEntity(
                        medicineId = s.medicineId,
                        medicineName = s.medicineName,
                        severity = severity.name,
                        currentStock = s.currentQuantity,
                        threshold = s.minThreshold,
                        message = "${if (s.isCritical) "Critical shortage" else "Low stock"}: ${s.currentQuantity} available (min ${s.minThreshold})."
                    )
                )
                created++
            }
        }
        return created
    }
}

@Singleton
class SupplierRepositoryImpl @Inject constructor(
    private val db: MediQODatabase
) : SupplierRepository {
    override fun observeSuppliers(): Flow<List<Supplier>> =
        db.supplierDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeSupplier(id: Long): Flow<Supplier?> =
        db.supplierDao().observeById(id).map { it?.toDomain() }

    override suspend fun addSupplier(supplier: Supplier): Result<Long> = runCatching {
        val code = supplier.supplierCode.ifBlank { "SUP-${System.currentTimeMillis().toString().takeLast(4)}" }
        db.supplierDao().insert(supplier.copy(supplierCode = code).toEntity())
    }

    override suspend fun updateSupplier(supplier: Supplier): Result<Unit> = runCatching {
        db.supplierDao().update(supplier.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun deleteSupplier(id: Long): Result<Unit> = runCatching {
        db.supplierDao().deleteById(id)
    }

    override fun observeSupplierPurchases(supplierId: Long): Flow<List<Purchase>> =
        db.purchaseDao().observeBySupplier(supplierId).map { list -> list.map { it.toDomain() } }
}

@Singleton
class PurchaseRepositoryImpl @Inject constructor(
    private val db: MediQODatabase
) : PurchaseRepository {
    override fun observePurchases(): Flow<List<Purchase>> =
        db.purchaseDao().observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getPurchaseWithItems(purchaseId: Long): PurchaseWithItems? {
        val purchase = db.purchaseDao().getById(purchaseId) ?: return null
        val items = db.purchaseDao().getItemsForPurchase(purchaseId)
        return PurchaseWithItems(purchase.toDomain(), items.map { it.toDomain() })
    }

    override suspend fun createAndConfirmPurchase(
        supplierId: Long,
        purchaseDate: String,
        items: List<PurchaseItem>,
        taxPercent: Double,
        discountAmount: Double,
        notes: String,
        confirmImmediately: Boolean
    ): Result<Long> = runCatching {
        require(items.isNotEmpty()) { "Add at least one medicine item" }
        val supplier = db.supplierDao().getById(supplierId) ?: throw IllegalArgumentException("Select a valid supplier")
        val subtotal = items.sumOf { it.quantity * it.unitCost }
        val taxable = (subtotal - discountAmount).coerceAtLeast(0.0)
        val taxAmount = taxable * (taxPercent / 100.0)
        val total = taxable + taxAmount
        val invoiceNo = "PO-${LocalDate.now().year}-${System.currentTimeMillis().toString().takeLast(5)}"

        db.withTransaction {
            val purchaseId = db.purchaseDao().insertPurchase(
                PurchaseEntity(
                    invoiceNumber = invoiceNo,
                    supplierId = supplierId,
                    supplierName = supplier.businessName,
                    purchaseDate = purchaseDate,
                    subtotal = subtotal,
                    taxAmount = taxAmount,
                    discountAmount = discountAmount,
                    totalAmount = total,
                    status = PurchaseStatus.DRAFT.name,
                    notes = notes.trim()
                )
            )
            db.purchaseDao().insertItems(
                items.map {
                    PurchaseItemEntity(
                        purchaseId = purchaseId,
                        medicineId = it.medicineId,
                        medicineName = it.medicineName,
                        batchNumber = it.batchNumber.trim().uppercase(),
                        expiryDate = it.expiryDate,
                        quantity = it.quantity,
                        unitCost = it.unitCost,
                        sellingPrice = it.sellingPrice,
                        lineTotal = it.quantity * it.unitCost
                    )
                }
            )
            if (confirmImmediately) {
                db.transactionDao().confirmPurchaseReceiptAtomically(
                    purchaseId = purchaseId,
                    purchaseDao = db.purchaseDao(),
                    batchDao = db.medicineBatchDao(),
                    medicineDao = db.medicineDao(),
                    movementDao = db.stockMovementDao()
                )
                db.notificationDao().insert(
                    NotificationEntity(
                        title = "Purchase $invoiceNo Confirmed",
                        message = "Stock updated from ${supplier.businessName} (${items.size} item(s)).",
                        type = "PURCHASE",
                        targetRoute = "purchase/invoice/$purchaseId"
                    )
                )
            }
            purchaseId
        }
    }

    override suspend fun confirmDraftPurchase(purchaseId: Long): Result<Unit> = runCatching {
        db.withTransaction {
            db.transactionDao().confirmPurchaseReceiptAtomically(
                purchaseId = purchaseId,
                purchaseDao = db.purchaseDao(),
                batchDao = db.medicineBatchDao(),
                medicineDao = db.medicineDao(),
                movementDao = db.stockMovementDao()
            )
        }
    }

    override suspend fun cancelPurchase(purchaseId: Long): Result<Unit> = runCatching {
        val existing = db.purchaseDao().getById(purchaseId) ?: throw IllegalStateException("Purchase not found")
        if (existing.status == PurchaseStatus.CONFIRMED.name) {
            throw IllegalStateException("Confirmed purchases cannot be cancelled after stock receipt.")
        }
        db.purchaseDao().updateStatus(purchaseId, PurchaseStatus.CANCELLED.name, System.currentTimeMillis())
    }
}

@Singleton
class BillingRepositoryImpl @Inject constructor(
    private val db: MediQODatabase,
    private val billingUseCase: CalculateBillingTotalsUseCase
) : BillingRepository {
    override fun observeSales(): Flow<List<Sale>> =
        db.saleDao().observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getSaleWithItems(saleId: Long): SaleWithItems? {
        val sale = db.saleDao().getById(saleId) ?: return null
        val items = db.saleDao().getItemsForSale(saleId)
        return SaleWithItems(sale.toDomain(), items.map { it.toDomain() })
    }

    override suspend fun completeSale(
        customerName: String,
        customerPhone: String,
        cartItems: List<CartItem>,
        discountPercent: Double,
        taxPercent: Double,
        paymentMethod: PaymentMethod,
        createdBy: String
    ): Result<SaleWithItems> = runCatching {
        if (cartItems.isEmpty()) throw IllegalArgumentException("Billing cart is empty")
        billingUseCase.validateStock(cartItems)?.let { throw IllegalStateException(it) }

        val totals = billingUseCase(cartItems, discountPercent, taxPercent)
        val invoiceNo = "INV-${LocalDate.now().year}-${System.currentTimeMillis().toString().takeLast(5)}"
        val saleEntity = SaleEntity(
            invoiceNumber = invoiceNo,
            customerName = customerName.trim().ifBlank { "Walk-in Customer" },
            customerPhone = customerPhone.trim(),
            saleDate = LocalDate.now().toString(),
            subtotal = totals.subtotal,
            discountPercent = discountPercent,
            discountAmount = totals.discountAmount,
            taxPercent = taxPercent,
            taxAmount = totals.taxAmount,
            totalAmount = totals.grandTotal,
            totalCogs = totals.totalCogs,
            paymentMethod = paymentMethod.name,
            createdBy = createdBy
        )
        val itemEntities = cartItems.map {
            SaleItemEntity(
                saleId = 0,
                medicineId = it.medicineId,
                medicineName = it.medicineName,
                batchId = it.batchId,
                batchNumber = it.batchNumber,
                quantity = it.quantity,
                unitPrice = it.unitPrice,
                unitCost = it.unitCost,
                lineTotal = it.quantity * it.unitPrice
            )
        }
        val saleId = db.withTransaction {
            db.transactionDao().insertSaleAtomically(
                sale = saleEntity,
                items = itemEntities,
                batchDao = db.medicineBatchDao(),
                movementDao = db.stockMovementDao(),
                saleDao = db.saleDao()
            )
        }
        getSaleWithItems(saleId)!!
    }
}

@Singleton
class AnalyticsRepositoryImpl @Inject constructor(
    private val db: MediQODatabase,
    private val expiryUseCase: CalculateExpiryStatusUseCase,
    private val profitUseCase: CalculateProfitMetricsUseCase
) : AnalyticsRepository {
    override fun observeAnalyticsSummary(): Flow<AnalyticsSummary> {
        return combine(
            db.saleDao().observeAll(),
            db.saleDao().observeAllItems(),
            db.medicineDao().observeAll(),
            db.medicineBatchDao().observeAll()
        ) { sales, saleItems, meds, batches ->
            val today = LocalDate.now()
            val medMap = meds.associateBy { it.id }

            val totalRevenue = sales.sumOf { it.totalAmount }
            val totalCogs = sales.sumOf { it.totalCogs }
            var inventoryVal = 0.0
            var expiredVal = 0.0
            batches.forEach { b ->
                val value = b.quantity * b.purchasePrice
                if (expiryUseCase.classify(b.expiryDate, today) == ExpiryStatus.EXPIRED || b.isQuarantined) {
                    expiredVal += value
                } else {
                    inventoryVal += value
                }
            }
            val breakdown = profitUseCase(
                totalRevenue = totalRevenue,
                totalCogs = totalCogs,
                invoiceCount = sales.size,
                inventoryValuation = inventoryVal,
                expiredStockValue = expiredVal
            )

            // Daily series (last 7 days)
            val dayFmt = DateTimeFormatter.ofPattern("dd MMM")
            val daily = (6L downTo 0L).map { offset ->
                val d = today.minusDays(offset)
                val daySales = sales.filter { it.saleDate == d.toString() }
                SalesPoint(d.format(dayFmt), daySales.sumOf { it.totalAmount }, daySales.sumOf { it.totalCogs }, daySales.size)
            }

            // Weekly series (4 weeks)
            val weekly = (3 downTo 0).map { weekIdx ->
                val end = today.minusDays((weekIdx * 7).toLong())
                val start = end.minusDays(6)
                val wkSales = sales.filter {
                    val d = runCatching { LocalDate.parse(it.saleDate) }.getOrNull() ?: return@filter false
                    !d.isBefore(start) && !d.isAfter(end)
                }
                SalesPoint("Wk ${4 - weekIdx}", wkSales.sumOf { it.totalAmount }, wkSales.sumOf { it.totalCogs }, wkSales.size)
            }

            // Monthly series (last 4 months)
            val monthFmt = DateTimeFormatter.ofPattern("MMM")
            val monthly = (3L downTo 0L).map { mo ->
                val m = today.minusMonths(mo)
                val moSales = sales.filter {
                    val d = runCatching { LocalDate.parse(it.saleDate) }.getOrNull() ?: return@filter false
                    d.year == m.year && d.month == m.month
                }
                SalesPoint(m.format(monthFmt), moSales.sumOf { it.totalAmount }, moSales.sumOf { it.totalCogs }, moSales.size)
            }

            val topMedicines = saleItems.groupBy { it.medicineId }.map { (medId, items) ->
                val med = medMap[medId]
                val rev = items.sumOf { it.lineTotal }
                val cogs = items.sumOf { it.unitCost * it.quantity }
                MedicineSalesMetric(
                    medicineId = medId,
                    medicineName = items.firstOrNull()?.medicineName ?: med?.name ?: "Medicine",
                    category = med?.category ?: "General",
                    unitsSold = items.sumOf { it.quantity },
                    revenue = rev,
                    cogs = cogs,
                    grossProfit = rev - cogs
                )
            }.sortedByDescending { it.revenue }

            val categories = topMedicines.groupBy { it.category }.map { (cat, list) ->
                CategorySalesMetric(cat, list.sumOf { it.revenue }, list.sumOf { it.unitsSold })
            }.sortedByDescending { it.revenue }

            AnalyticsSummary(
                profitBreakdown = breakdown,
                dailySeries = daily,
                weeklySeries = weekly,
                monthlySeries = monthly,
                topMedicines = topMedicines,
                categoryBreakdown = categories
            )
        }
    }
}
