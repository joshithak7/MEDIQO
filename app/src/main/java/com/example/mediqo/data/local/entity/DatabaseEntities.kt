package com.example.mediqo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pharmacists",
    indices = [Index(value = ["email"], unique = true)]
)
data class PharmacistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "full_name") val fullName: String,
    val email: String,
    val phone: String,
    @ColumnInfo(name = "license_number") val licenseNumber: String,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    @ColumnInfo(name = "password_salt") val passwordSalt: String,
    val role: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "reset_code_hash") val resetCodeHash: String? = null,
    @ColumnInfo(name = "reset_expires_at") val resetExpiresAt: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "suppliers",
    indices = [Index(value = ["supplier_code"], unique = true)]
)
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "supplier_code") val supplierCode: String,
    @ColumnInfo(name = "business_name") val businessName: String,
    @ColumnInfo(name = "contact_person") val contactPerson: String,
    val phone: String,
    val email: String,
    val city: String,
    val state: String,
    val address: String,
    @ColumnInfo(name = "lead_time_days") val leadTimeDays: Int = 3,
    @ColumnInfo(name = "payment_terms") val paymentTerms: String = "Net 30",
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "medicines",
    foreignKeys = [
        ForeignKey(
            entity = SupplierEntity::class,
            parentColumns = ["id"],
            childColumns = ["supplier_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["name"]),
        Index(value = ["category"]),
        Index(value = ["supplier_id"])
    ]
)
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "generic_name") val genericName: String,
    val category: String,
    val manufacturer: String,
    val sku: String = "",
    val unit: String = "Strip",
    @ColumnInfo(name = "supplier_id") val supplierId: Long? = null,
    @ColumnInfo(name = "min_stock_threshold") val minStockThreshold: Int = 20,
    @ColumnInfo(name = "purchase_price") val purchasePrice: Double,
    @ColumnInfo(name = "selling_price") val sellingPrice: Double,
    @ColumnInfo(name = "gst_percent") val gstPercent: Double = 12.0,
    val description: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "medicine_batches",
    foreignKeys = [
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicine_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SupplierEntity::class,
            parentColumns = ["id"],
            childColumns = ["supplier_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["medicine_id", "batch_number"], unique = true),
        Index(value = ["expiry_date"]),
        Index(value = ["supplier_id"])
    ]
)
data class MedicineBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "medicine_id") val medicineId: Long,
    @ColumnInfo(name = "batch_number") val batchNumber: String,
    @ColumnInfo(name = "expiry_date") val expiryDate: String,
    val quantity: Int,
    @ColumnInfo(name = "purchase_price") val purchasePrice: Double,
    @ColumnInfo(name = "selling_price") val sellingPrice: Double,
    @ColumnInfo(name = "supplier_id") val supplierId: Long? = null,
    @ColumnInfo(name = "is_quarantined") val isQuarantined: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "prescriptions",
    indices = [Index(value = ["prescription_code"], unique = true)]
)
data class PrescriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "prescription_code") val prescriptionCode: String,
    @ColumnInfo(name = "patient_name") val patientName: String,
    @ColumnInfo(name = "doctor_name") val doctorName: String,
    @ColumnInfo(name = "file_uri") val fileUri: String = "",
    @ColumnInfo(name = "file_type") val fileType: String = "IMAGE",
    @ColumnInfo(name = "raw_ocr_text") val rawOcrText: String = "",
    @ColumnInfo(name = "extracted_items_json") val extractedItemsJson: String = "[]",
    val status: String = "PENDING_REVIEW",
    @ColumnInfo(name = "verified_by") val verifiedBy: String? = null,
    @ColumnInfo(name = "verified_at") val verifiedAt: Long? = null,
    @ColumnInfo(name = "pharmacist_notes") val pharmacistNotes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "purchases",
    foreignKeys = [
        ForeignKey(
            entity = SupplierEntity::class,
            parentColumns = ["id"],
            childColumns = ["supplier_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["invoice_number"], unique = true),
        Index(value = ["supplier_id"]),
        Index(value = ["purchase_date"])
    ]
)
data class PurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "invoice_number") val invoiceNumber: String,
    @ColumnInfo(name = "supplier_id") val supplierId: Long,
    @ColumnInfo(name = "supplier_name") val supplierName: String,
    @ColumnInfo(name = "purchase_date") val purchaseDate: String,
    val subtotal: Double,
    @ColumnInfo(name = "tax_amount") val taxAmount: Double,
    @ColumnInfo(name = "discount_amount") val discountAmount: Double,
    @ColumnInfo(name = "total_amount") val totalAmount: Double,
    val status: String,
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "purchase_items",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchase_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicine_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["purchase_id"]),
        Index(value = ["medicine_id"])
    ]
)
data class PurchaseItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "purchase_id") val purchaseId: Long,
    @ColumnInfo(name = "medicine_id") val medicineId: Long,
    @ColumnInfo(name = "medicine_name") val medicineName: String,
    @ColumnInfo(name = "batch_number") val batchNumber: String,
    @ColumnInfo(name = "expiry_date") val expiryDate: String,
    val quantity: Int,
    @ColumnInfo(name = "unit_cost") val unitCost: Double,
    @ColumnInfo(name = "selling_price") val sellingPrice: Double,
    @ColumnInfo(name = "line_total") val lineTotal: Double
)

@Entity(
    tableName = "sales",
    indices = [
        Index(value = ["invoice_number"], unique = true),
        Index(value = ["sale_date"])
    ]
)
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "invoice_number") val invoiceNumber: String,
    @ColumnInfo(name = "customer_name") val customerName: String,
    @ColumnInfo(name = "customer_phone") val customerPhone: String = "",
    @ColumnInfo(name = "sale_date") val saleDate: String,
    val subtotal: Double,
    @ColumnInfo(name = "discount_percent") val discountPercent: Double,
    @ColumnInfo(name = "discount_amount") val discountAmount: Double,
    @ColumnInfo(name = "tax_percent") val taxPercent: Double,
    @ColumnInfo(name = "tax_amount") val taxAmount: Double,
    @ColumnInfo(name = "total_amount") val totalAmount: Double,
    @ColumnInfo(name = "total_cogs") val totalCogs: Double,
    @ColumnInfo(name = "payment_method") val paymentMethod: String,
    @ColumnInfo(name = "created_by") val createdBy: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["sale_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicine_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = MedicineBatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batch_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["sale_id"]),
        Index(value = ["medicine_id"]),
        Index(value = ["batch_id"])
    ]
)
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "sale_id") val saleId: Long,
    @ColumnInfo(name = "medicine_id") val medicineId: Long,
    @ColumnInfo(name = "medicine_name") val medicineName: String,
    @ColumnInfo(name = "batch_id") val batchId: Long,
    @ColumnInfo(name = "batch_number") val batchNumber: String,
    val quantity: Int,
    @ColumnInfo(name = "unit_price") val unitPrice: Double,
    @ColumnInfo(name = "unit_cost") val unitCost: Double,
    @ColumnInfo(name = "line_total") val lineTotal: Double
)

@Entity(
    tableName = "stock_movements",
    indices = [
        Index(value = ["medicine_id"]),
        Index(value = ["created_at"])
    ]
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "medicine_id") val medicineId: Long,
    @ColumnInfo(name = "medicine_name") val medicineName: String,
    @ColumnInfo(name = "batch_id") val batchId: Long? = null,
    @ColumnInfo(name = "batch_number") val batchNumber: String = "",
    @ColumnInfo(name = "movement_type") val movementType: String,
    @ColumnInfo(name = "quantity_change") val quantityChange: Int,
    @ColumnInfo(name = "reference_type") val referenceType: String = "",
    @ColumnInfo(name = "reference_id") val referenceId: String = "",
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "stock_alerts",
    indices = [
        Index(value = ["medicine_id"]),
        Index(value = ["is_resolved"])
    ]
)
data class StockAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "medicine_id") val medicineId: Long,
    @ColumnInfo(name = "medicine_name") val medicineName: String,
    @ColumnInfo(name = "batch_id") val batchId: Long? = null,
    @ColumnInfo(name = "batch_number") val batchNumber: String? = null,
    val severity: String,
    @ColumnInfo(name = "current_stock") val currentStock: Int,
    val threshold: Int,
    val message: String,
    @ColumnInfo(name = "is_resolved") val isResolved: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["is_read"]), Index(value = ["created_at"])]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val type: String,
    @ColumnInfo(name = "target_route") val targetRoute: String = "",
    @ColumnInfo(name = "is_read") val isRead: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)
