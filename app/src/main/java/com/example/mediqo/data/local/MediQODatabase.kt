package com.example.mediqo.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.mediqo.data.local.dao.MedicineBatchDao
import com.example.mediqo.data.local.dao.MedicineDao
import com.example.mediqo.data.local.dao.NotificationDao
import com.example.mediqo.data.local.dao.PharmacistDao
import com.example.mediqo.data.local.dao.PrescriptionDao
import com.example.mediqo.data.local.dao.PurchaseDao
import com.example.mediqo.data.local.dao.SaleDao
import com.example.mediqo.data.local.dao.StockAlertDao
import com.example.mediqo.data.local.dao.StockMovementDao
import com.example.mediqo.data.local.dao.SupplierDao
import com.example.mediqo.data.local.dao.TransactionDao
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

@Database(
    entities = [
        PharmacistEntity::class,
        SupplierEntity::class,
        MedicineEntity::class,
        MedicineBatchEntity::class,
        PrescriptionEntity::class,
        PurchaseEntity::class,
        PurchaseItemEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        StockMovementEntity::class,
        StockAlertEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MediQODatabase : RoomDatabase() {
    abstract fun pharmacistDao(): PharmacistDao
    abstract fun supplierDao(): SupplierDao
    abstract fun medicineDao(): MedicineDao
    abstract fun medicineBatchDao(): MedicineBatchDao
    abstract fun prescriptionDao(): PrescriptionDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun saleDao(): SaleDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun stockAlertDao(): StockAlertDao
    abstract fun notificationDao(): NotificationDao
    abstract fun transactionDao(): TransactionDao
}
