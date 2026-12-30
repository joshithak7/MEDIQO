package com.example.mediqo.domain.model

enum class UserRole(val displayName: String) {
    OWNER("Pharmacy Owner"),
    PHARMACIST("Pharmacist"),
    STAFF("Pharmacy Staff")
}

data class Pharmacist(
    val id: Long,
    val fullName: String,
    val email: String,
    val phone: String,
    val licenseNumber: String,
    val role: UserRole,
    val isActive: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

data class AuthSession(
    val pharmacist: Pharmacist,
    val tokenExpiresAt: Long,
    val isOfflineDemoSession: Boolean
)

enum class ExpiryStatus(val label: String) {
    EXPIRED("Expired"),
    NEAR_30("≤ 30 Days"),
    NEAR_60("≤ 60 Days"),
    NEAR_90("≤ 90 Days"),
    SAFE("Safe")
}

enum class StockMovementType(val label: String) {
    PURCHASE_IN("Purchase Receipt"),
    SALE_OUT("Sale Dispensed"),
    MANUAL_ADJUSTMENT("Manual Adjustment"),
    EXPIRED_WRITE_OFF("Expired Write-Off"),
    RETURN("Customer Return")
}

enum class PrescriptionStatus(val label: String) {
    PENDING_REVIEW("Pending Review"),
    VERIFIED("Verified"),
    REJECTED("Rejected")
}

enum class AlertSeverity(val label: String) {
    CRITICAL("Critical"),
    LOW("Low Stock"),
    EXPIRY_URGENT("Expiring Soon"),
    EXPIRY_UPCOMING("Upcoming Expiry")
}

enum class NotificationType(val label: String) {
    EXPIRY("Expiry"),
    LOW_STOCK("Low Stock"),
    PRESCRIPTION("Prescription"),
    PURCHASE("Purchase"),
    SALE("Billing"),
    SYSTEM("System")
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    CARD("Card")
}

enum class PurchaseStatus(val label: String) {
    DRAFT("Draft"),
    CONFIRMED("Confirmed"),
    CANCELLED("Cancelled")
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    CSV("CSV Spreadsheet", "csv", "text/csv"),
    EXCEL("Excel Compatible", "xls", "application/vnd.ms-excel"),
    PDF("PDF Report", "pdf", "application/pdf")
}

data class Medicine(
    val id: Long = 0,
    val name: String,
    val genericName: String,
    val category: String,
    val manufacturer: String,
    val sku: String = "",
    val unit: String = "Strip",
    val supplierId: Long? = null,
    val supplierName: String = "",
    val minStockThreshold: Int = 20,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val gstPercent: Double = 12.0,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class MedicineBatch(
    val id: Long = 0,
    val medicineId: Long,
    val medicineName: String = "",
    val category: String = "",
    val batchNumber: String,
    val expiryDate: String, // ISO YYYY-MM-DD
    val quantity: Int,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val supplierId: Long? = null,
    val isQuarantined: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class MedicineWithBatches(
    val medicine: Medicine,
    val batches: List<MedicineBatch>,
    val saleableQuantity: Int,
    val expiredQuantity: Int,
    val earliestExpiryDate: String?,
    val expiryStatus: ExpiryStatus,
    val isLowStock: Boolean,
    val isCriticalStock: Boolean
)

data class StockMovement(
    val id: Long = 0,
    val medicineId: Long,
    val medicineName: String = "",
    val batchId: Long? = null,
    val batchNumber: String = "",
    val movementType: StockMovementType,
    val quantityChange: Int, // positive = in, negative = out
    val referenceType: String = "",
    val referenceId: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class ExtractedMedicineItem(
    val name: String,
    val dosage: String,
    val frequency: String,
    val duration: String,
    val quantityHint: String = ""
)

data class Prescription(
    val id: Long = 0,
    val prescriptionCode: String,
    val patientName: String,
    val doctorName: String,
    val fileUri: String = "",
    val fileType: String = "IMAGE",
    val rawOcrText: String = "",
    val extractedItems: List<ExtractedMedicineItem> = emptyList(),
    val status: PrescriptionStatus = PrescriptionStatus.PENDING_REVIEW,
    val verifiedBy: String? = null,
    val verifiedAt: Long? = null,
    val pharmacistNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class Supplier(
    val id: Long = 0,
    val supplierCode: String,
    val businessName: String,
    val contactPerson: String,
    val phone: String,
    val email: String,
    val city: String,
    val state: String,
    val address: String,
    val leadTimeDays: Int = 3,
    val paymentTerms: String = "Net 30",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class PurchaseItem(
    val id: Long = 0,
    val purchaseId: Long = 0,
    val medicineId: Long,
    val medicineName: String,
    val batchNumber: String,
    val expiryDate: String,
    val quantity: Int,
    val unitCost: Double,
    val sellingPrice: Double,
    val lineTotal: Double = quantity * unitCost
)

data class Purchase(
    val id: Long = 0,
    val invoiceNumber: String,
    val supplierId: Long,
    val supplierName: String,
    val purchaseDate: String,
    val subtotal: Double,
    val taxAmount: Double,
    val discountAmount: Double,
    val totalAmount: Double,
    val status: PurchaseStatus,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class PurchaseWithItems(
    val purchase: Purchase,
    val items: List<PurchaseItem>
)

data class SaleItem(
    val id: Long = 0,
    val saleId: Long = 0,
    val medicineId: Long,
    val medicineName: String,
    val batchId: Long,
    val batchNumber: String,
    val quantity: Int,
    val unitPrice: Double,
    val unitCost: Double,
    val lineTotal: Double = quantity * unitPrice
)

data class Sale(
    val id: Long = 0,
    val invoiceNumber: String,
    val customerName: String,
    val customerPhone: String = "",
    val saleDate: String,
    val subtotal: Double,
    val discountPercent: Double,
    val discountAmount: Double,
    val taxPercent: Double,
    val taxAmount: Double,
    val totalAmount: Double,
    val totalCogs: Double,
    val paymentMethod: PaymentMethod,
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class SaleWithItems(
    val sale: Sale,
    val items: List<SaleItem>
)

data class CartItem(
    val medicineId: Long,
    val medicineName: String,
    val batchId: Long,
    val batchNumber: String,
    val availableQuantity: Int,
    val quantity: Int,
    val unitPrice: Double,
    val unitCost: Double,
    val gstPercent: Double
) {
    val lineTotal: Double get() = quantity * unitPrice
}

data class BillingTotals(
    val subtotal: Double,
    val discountAmount: Double,
    val taxableAmount: Double,
    val taxAmount: Double,
    val grandTotal: Double,
    val totalCogs: Double
)

data class StockAlert(
    val id: Long = 0,
    val medicineId: Long,
    val medicineName: String,
    val batchId: Long? = null,
    val batchNumber: String? = null,
    val severity: AlertSeverity,
    val currentStock: Int,
    val threshold: Int,
    val message: String,
    val isResolved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class ReorderSuggestion(
    val medicineId: Long,
    val medicineName: String,
    val category: String,
    val currentQuantity: Int,
    val minThreshold: Int,
    val suggestedOrderQuantity: Int,
    val estimatedUnitCost: Double,
    val estimatedOrderCost: Double,
    val preferredSupplierId: Long?,
    val preferredSupplierName: String,
    val isCritical: Boolean
)

data class AppNotification(
    val id: Long = 0,
    val title: String,
    val message: String,
    val type: NotificationType,
    val targetRoute: String = "",
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class SalesPoint(
    val label: String,
    val revenue: Double,
    val cogs: Double = 0.0,
    val invoiceCount: Int = 0
)

data class MedicineSalesMetric(
    val medicineId: Long,
    val medicineName: String,
    val category: String,
    val unitsSold: Int,
    val revenue: Double,
    val cogs: Double,
    val grossProfit: Double
)

data class CategorySalesMetric(
    val category: String,
    val revenue: Double,
    val unitsSold: Int
)

data class ProfitBreakdown(
    val totalRevenue: Double,
    val totalCogs: Double,
    val grossProfit: Double,
    val grossMarginPercent: Double,
    val invoiceCount: Int,
    val averageInvoiceValue: Double,
    val inventoryValuation: Double,
    val expiredStockValue: Double
)

data class DashboardSummary(
    val todaySales: Double,
    val weeklyRevenue: Double,
    val monthlyRevenue: Double,
    val todayInvoices: Int,
    val activeMedicines: Int,
    val totalInventoryValue: Double,
    val lowStockCount: Int,
    val criticalStockCount: Int,
    val expiredBatchCount: Int,
    val expiringSoonCount: Int,
    val unreadNotifications: Int,
    val pendingPrescriptions: Int,
    val weeklySalesTrend: List<SalesPoint>,
    val recentSales: List<Sale>,
    val recentPurchases: List<Purchase>
)

data class AnalyticsSummary(
    val profitBreakdown: ProfitBreakdown,
    val dailySeries: List<SalesPoint>,
    val weeklySeries: List<SalesPoint>,
    val monthlySeries: List<SalesPoint>,
    val topMedicines: List<MedicineSalesMetric>,
    val categoryBreakdown: List<CategorySalesMetric>
)

data class PharmacyProfile(
    val pharmacyName: String = "MediQO Care Pharmacy",
    val ownerName: String = "Dr. Ananya Rao",
    val drugLicenseNo: String = "DL-KA-2026-08421",
    val gstNumber: String = "29AABCM1234F1Z5",
    val phone: String = "+91 98765 43210",
    val email: String = "contact@mediqo-demo.local",
    val address: String = "42 Health Avenue, Indiranagar, Bengaluru 560038"
)

data class AppSettings(
    val expiryAlertDays30: Boolean = true,
    val expiryAlertDays60: Boolean = true,
    val expiryAlertDays90: Boolean = false,
    val dailyReminderEnabled: Boolean = true,
    val lowStockAlertsEnabled: Boolean = true,
    val defaultTaxPercent: Double = 12.0,
    val defaultDiscountPercent: Double = 0.0,
    val currencySymbol: String = "₹",
    val serverBaseUrl: String = "http://10.0.2.2:5000/api/",
    val offlineDemoMode: Boolean = true,
    val autoSyncEnabled: Boolean = false
)
