package com.example.mediqo.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.mediqo.data.local.entity.MedicineBatchEntity
import com.example.mediqo.data.local.entity.MedicineEntity
import com.example.mediqo.data.local.entity.NotificationEntity
import com.example.mediqo.data.local.entity.PharmacistEntity
import com.example.mediqo.data.local.entity.PrescriptionEntity
import com.example.mediqo.data.local.entity.PurchaseEntity
import com.example.mediqo.data.local.entity.PurchaseItemEntity
import com.example.mediqo.data.local.entity.SaleEntity
import com.example.mediqo.data.local.entity.SaleItemEntity
import com.example.mediqo.data.local.entity.StockAlertEntity
import com.example.mediqo.data.local.entity.StockMovementEntity
import com.example.mediqo.data.local.entity.SupplierEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PharmacistDao {
    @Query("SELECT * FROM pharmacists WHERE email = :email LIMIT 1")
    suspend fun getByEmail(email: String): PharmacistEntity?

    @Query("SELECT * FROM pharmacists WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PharmacistEntity?

    @Query("SELECT COUNT(*) FROM pharmacists")
    suspend fun count(): Int

    @Query("SELECT * FROM pharmacists ORDER BY role ASC, full_name ASC")
    fun observeAll(): Flow<List<PharmacistEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: PharmacistEntity): Long

    @Update
    suspend fun update(entity: PharmacistEntity)

    @Query("UPDATE pharmacists SET reset_code_hash = :codeHash, reset_expires_at = :expiresAt, updated_at = :updatedAt WHERE email = :email")
    suspend fun setResetCode(email: String, codeHash: String?, expiresAt: Long?, updatedAt: Long)

    @Query("UPDATE pharmacists SET password_hash = :hash, password_salt = :salt, reset_code_hash = NULL, reset_expires_at = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun updatePassword(id: Long, hash: String, salt: String, updatedAt: Long)

    @Query("UPDATE pharmacists SET role = :role, is_active = :isActive, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateRole(id: Long, role: String, isActive: Boolean, updatedAt: Long)
}

@Dao
interface SupplierDao {
    @Query("SELECT * FROM suppliers ORDER BY business_name ASC")
    fun observeAll(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<SupplierEntity?>

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SupplierEntity?

    @Query("SELECT * FROM suppliers")
    suspend fun getAll(): List<SupplierEntity>

    @Query("SELECT COUNT(*) FROM suppliers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: SupplierEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entities: List<SupplierEntity>): List<Long>

    @Update
    suspend fun update(entity: SupplierEntity)

    @Query("DELETE FROM suppliers WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicines ORDER BY name ASC")
    fun observeAll(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<MedicineEntity?>

    @Query("SELECT * FROM medicines WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MedicineEntity?

    @Query("SELECT * FROM medicines ORDER BY name ASC")
    suspend fun getAll(): List<MedicineEntity>

    @Query("SELECT COUNT(*) FROM medicines")
    suspend fun count(): Int

    @Query("SELECT DISTINCT category FROM medicines ORDER BY category ASC")
    fun observeCategories(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: MedicineEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entities: List<MedicineEntity>): List<Long>

    @Update
    suspend fun update(entity: MedicineEntity)

    @Query("UPDATE medicines SET min_stock_threshold = :threshold, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateThreshold(id: Long, threshold: Int, updatedAt: Long)

    @Query("DELETE FROM medicines WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MedicineBatchDao {
    @Query("SELECT * FROM medicine_batches ORDER BY expiry_date ASC")
    fun observeAll(): Flow<List<MedicineBatchEntity>>

    @Query("SELECT * FROM medicine_batches ORDER BY expiry_date ASC")
    suspend fun getAll(): List<MedicineBatchEntity>

    @Query("SELECT * FROM medicine_batches WHERE medicine_id = :medicineId ORDER BY expiry_date ASC")
    fun observeByMedicine(medicineId: Long): Flow<List<MedicineBatchEntity>>

    @Query("SELECT * FROM medicine_batches WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MedicineBatchEntity?

    @Query("SELECT * FROM medicine_batches WHERE medicine_id = :medicineId AND batch_number = :batchNumber LIMIT 1")
    suspend fun getByMedicineAndBatch(medicineId: Long, batchNumber: String): MedicineBatchEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: MedicineBatchEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entities: List<MedicineBatchEntity>): List<Long>

    @Update
    suspend fun update(entity: MedicineBatchEntity)

    @Query("UPDATE medicine_batches SET quantity = :newQuantity, updated_at = :updatedAt WHERE id = :batchId")
    suspend fun updateQuantity(batchId: Long, newQuantity: Int, updatedAt: Long)

    @Query("UPDATE medicine_batches SET is_quarantined = :quarantined, updated_at = :updatedAt WHERE id = :batchId")
    suspend fun setQuarantined(batchId: Long, quarantined: Boolean, updatedAt: Long)
}

@Dao
interface PrescriptionDao {
    @Query("SELECT * FROM prescriptions ORDER BY created_at DESC")
    fun observeAll(): Flow<List<PrescriptionEntity>>

    @Query("SELECT * FROM prescriptions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PrescriptionEntity?

    @Query("SELECT COUNT(*) FROM prescriptions WHERE status = 'PENDING_REVIEW'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM prescriptions")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: PrescriptionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entities: List<PrescriptionEntity>)

    @Update
    suspend fun update(entity: PrescriptionEntity)

    @Query("DELETE FROM prescriptions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PurchaseDao {
    @Query("SELECT * FROM purchases ORDER BY created_at DESC")
    fun observeAll(): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases WHERE supplier_id = :supplierId ORDER BY created_at DESC")
    fun observeBySupplier(supplierId: Long): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PurchaseEntity?

    @Query("SELECT * FROM purchase_items WHERE purchase_id = :purchaseId")
    suspend fun getItemsForPurchase(purchaseId: Long): List<PurchaseItemEntity>

    @Query("SELECT COUNT(*) FROM purchases")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPurchase(entity: PurchaseEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItems(items: List<PurchaseItemEntity>)

    @Query("UPDATE purchases SET status = :status, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, updatedAt: Long)
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales ORDER BY created_at DESC")
    fun observeAll(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SaleEntity?

    @Query("SELECT * FROM sale_items WHERE sale_id = :saleId")
    suspend fun getItemsForSale(saleId: Long): List<SaleItemEntity>

    @Query("SELECT * FROM sale_items")
    fun observeAllItems(): Flow<List<SaleItemEntity>>

    @Query("SELECT COUNT(*) FROM sales")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSale(entity: SaleEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItems(items: List<SaleItemEntity>)
}

@Dao
interface StockMovementDao {
    @Query("SELECT * FROM stock_movements ORDER BY created_at DESC")
    fun observeAll(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements WHERE medicine_id = :medicineId ORDER BY created_at DESC")
    fun observeByMedicine(medicineId: Long): Flow<List<StockMovementEntity>>

    @Insert
    suspend fun insert(entity: StockMovementEntity): Long

    @Insert
    suspend fun insertAll(entities: List<StockMovementEntity>)
}

@Dao
interface StockAlertDao {
    @Query("SELECT * FROM stock_alerts ORDER BY is_resolved ASC, created_at DESC")
    fun observeAll(): Flow<List<StockAlertEntity>>

    @Query("SELECT COUNT(*) FROM stock_alerts WHERE medicine_id = :medicineId AND severity = :severity AND is_resolved = 0 AND (batch_id = :batchId OR (:batchId IS NULL AND batch_id IS NULL))")
    suspend fun countActive(medicineId: Long, batchId: Long?, severity: String): Int

    @Insert
    suspend fun insert(entity: StockAlertEntity): Long

    @Insert
    suspend fun insertAll(entities: List<StockAlertEntity>)

    @Query("UPDATE stock_alerts SET is_resolved = 1 WHERE id = :id")
    suspend fun resolve(id: Long)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY created_at DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE is_read = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications")
    suspend fun count(): Int

    @Insert
    suspend fun insert(entity: NotificationEntity): Long

    @Insert
    suspend fun insertAll(entities: List<NotificationEntity>)

    @Query("UPDATE notifications SET is_read = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE notifications SET is_read = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notifications WHERE is_read = 1")
    suspend fun deleteRead()
}

/**
 * Coordinates atomic multi-table database transactions for inventory consistency.
 */
@Dao
interface TransactionDao {
    @Transaction
    suspend fun insertSaleAtomically(
        sale: SaleEntity,
        items: List<SaleItemEntity>,
        batchDao: MedicineBatchDao,
        movementDao: StockMovementDao,
        saleDao: SaleDao
    ): Long {
        // Validate every batch quantity before mutating stock
        for (item in items) {
            val batch = batchDao.getById(item.batchId)
                ?: throw IllegalStateException("Batch ${item.batchNumber} not found")
            if (batch.isQuarantined) {
                throw IllegalStateException("Batch ${item.batchNumber} is quarantined and cannot be sold")
            }
            if (batch.quantity < item.quantity) {
                throw IllegalStateException("Insufficient stock for ${item.medicineName} (${batch.batchNumber}): ${batch.quantity} left")
            }
        }
        val saleId = saleDao.insertSale(sale)
        val withSaleId = items.map { it.copy(saleId = saleId) }
        saleDao.insertItems(withSaleId)
        val now = System.currentTimeMillis()
        for (item in withSaleId) {
            val batch = batchDao.getById(item.batchId)!!
            batchDao.updateQuantity(batch.id, batch.quantity - item.quantity, now)
            movementDao.insert(
                StockMovementEntity(
                    medicineId = item.medicineId,
                    medicineName = item.medicineName,
                    batchId = batch.id,
                    batchNumber = batch.batchNumber,
                    movementType = "SALE_OUT",
                    quantityChange = -item.quantity,
                    referenceType = "SALE",
                    referenceId = sale.invoiceNumber,
                    notes = "Sold to ${sale.customerName}",
                    createdAt = now
                )
            )
        }
        return saleId
    }

    @Transaction
    suspend fun confirmPurchaseReceiptAtomically(
        purchaseId: Long,
        purchaseDao: PurchaseDao,
        batchDao: MedicineBatchDao,
        medicineDao: MedicineDao,
        movementDao: StockMovementDao
    ) {
        val purchase = purchaseDao.getById(purchaseId)
            ?: throw IllegalStateException("Purchase not found")
        if (purchase.status == "CONFIRMED") return
        val items = purchaseDao.getItemsForPurchase(purchaseId)
        val now = System.currentTimeMillis()
        for (item in items) {
            val existing = batchDao.getByMedicineAndBatch(item.medicineId, item.batchNumber)
            val batchId = if (existing != null) {
                batchDao.update(
                    existing.copy(
                        quantity = existing.quantity + item.quantity,
                        expiryDate = item.expiryDate,
                        purchasePrice = item.unitCost,
                        sellingPrice = item.sellingPrice,
                        updatedAt = now
                    )
                )
                existing.id
            } else {
                batchDao.insert(
                    MedicineBatchEntity(
                        medicineId = item.medicineId,
                        batchNumber = item.batchNumber,
                        expiryDate = item.expiryDate,
                        quantity = item.quantity,
                        purchasePrice = item.unitCost,
                        sellingPrice = item.sellingPrice,
                        supplierId = purchase.supplierId,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
            medicineDao.getById(item.medicineId)?.let { med ->
                medicineDao.update(
                    med.copy(
                        purchasePrice = item.unitCost,
                        sellingPrice = item.sellingPrice,
                        supplierId = purchase.supplierId,
                        updatedAt = now
                    )
                )
            }
            movementDao.insert(
                StockMovementEntity(
                    medicineId = item.medicineId,
                    medicineName = item.medicineName,
                    batchId = batchId,
                    batchNumber = item.batchNumber,
                    movementType = "PURCHASE_IN",
                    quantityChange = item.quantity,
                    referenceType = "PURCHASE",
                    referenceId = purchase.invoiceNumber,
                    notes = "Received from ${purchase.supplierName}",
                    createdAt = now
                )
            )
        }
        purchaseDao.updateStatus(purchaseId, "CONFIRMED", now)
    }
}
