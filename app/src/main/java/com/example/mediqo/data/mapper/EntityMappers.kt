package com.example.mediqo.data.mapper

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
import com.example.mediqo.domain.model.AlertSeverity
import com.example.mediqo.domain.model.AppNotification
import com.example.mediqo.domain.model.ExtractedMedicineItem
import com.example.mediqo.domain.model.Medicine
import com.example.mediqo.domain.model.MedicineBatch
import com.example.mediqo.domain.model.NotificationType
import com.example.mediqo.domain.model.PaymentMethod
import com.example.mediqo.domain.model.Pharmacist
import com.example.mediqo.domain.model.Prescription
import com.example.mediqo.domain.model.PrescriptionStatus
import com.example.mediqo.domain.model.Purchase
import com.example.mediqo.domain.model.PurchaseItem
import com.example.mediqo.domain.model.PurchaseStatus
import com.example.mediqo.domain.model.Sale
import com.example.mediqo.domain.model.SaleItem
import com.example.mediqo.domain.model.StockAlert
import com.example.mediqo.domain.model.StockMovement
import com.example.mediqo.domain.model.StockMovementType
import com.example.mediqo.domain.model.Supplier
import com.example.mediqo.domain.model.UserRole
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

fun PharmacistEntity.toDomain() = Pharmacist(
    id = id,
    fullName = fullName,
    email = email,
    phone = phone,
    licenseNumber = licenseNumber,
    role = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.PHARMACIST),
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun SupplierEntity.toDomain() = Supplier(
    id = id,
    supplierCode = supplierCode,
    businessName = businessName,
    contactPerson = contactPerson,
    phone = phone,
    email = email,
    city = city,
    state = state,
    address = address,
    leadTimeDays = leadTimeDays,
    paymentTerms = paymentTerms,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Supplier.toEntity() = SupplierEntity(
    id = id,
    supplierCode = supplierCode,
    businessName = businessName,
    contactPerson = contactPerson,
    phone = phone,
    email = email,
    city = city,
    state = state,
    address = address,
    leadTimeDays = leadTimeDays,
    paymentTerms = paymentTerms,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MedicineEntity.toDomain(supplierName: String = "") = Medicine(
    id = id,
    name = name,
    genericName = genericName,
    category = category,
    manufacturer = manufacturer,
    sku = sku,
    unit = unit,
    supplierId = supplierId,
    supplierName = supplierName,
    minStockThreshold = minStockThreshold,
    purchasePrice = purchasePrice,
    sellingPrice = sellingPrice,
    gstPercent = gstPercent,
    description = description,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Medicine.toEntity() = MedicineEntity(
    id = id,
    name = name,
    genericName = genericName,
    category = category,
    manufacturer = manufacturer,
    sku = sku,
    unit = unit,
    supplierId = supplierId,
    minStockThreshold = minStockThreshold,
    purchasePrice = purchasePrice,
    sellingPrice = sellingPrice,
    gstPercent = gstPercent,
    description = description,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MedicineBatchEntity.toDomain(medicineName: String = "", category: String = "") = MedicineBatch(
    id = id,
    medicineId = medicineId,
    medicineName = medicineName,
    category = category,
    batchNumber = batchNumber,
    expiryDate = expiryDate,
    quantity = quantity,
    purchasePrice = purchasePrice,
    sellingPrice = sellingPrice,
    supplierId = supplierId,
    isQuarantined = isQuarantined,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MedicineBatch.toEntity() = MedicineBatchEntity(
    id = id,
    medicineId = medicineId,
    batchNumber = batchNumber,
    expiryDate = expiryDate,
    quantity = quantity,
    purchasePrice = purchasePrice,
    sellingPrice = sellingPrice,
    supplierId = supplierId,
    isQuarantined = isQuarantined,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun StockMovementEntity.toDomain() = StockMovement(
    id = id,
    medicineId = medicineId,
    medicineName = medicineName,
    batchId = batchId,
    batchNumber = batchNumber,
    movementType = runCatching { StockMovementType.valueOf(movementType) }
        .getOrDefault(StockMovementType.MANUAL_ADJUSTMENT),
    quantityChange = quantityChange,
    referenceType = referenceType,
    referenceId = referenceId,
    notes = notes,
    createdAt = createdAt
)

private val extractedListType = object : TypeToken<List<ExtractedMedicineItem>>() {}.type

fun PrescriptionEntity.toDomain(gson: Gson) = Prescription(
    id = id,
    prescriptionCode = prescriptionCode,
    patientName = patientName,
    doctorName = doctorName,
    fileUri = fileUri,
    fileType = fileType,
    rawOcrText = rawOcrText,
    extractedItems = runCatching {
        gson.fromJson<List<ExtractedMedicineItem>>(extractedItemsJson, extractedListType)
    }.getOrNull().orEmpty(),
    status = runCatching { PrescriptionStatus.valueOf(status) }
        .getOrDefault(PrescriptionStatus.PENDING_REVIEW),
    verifiedBy = verifiedBy,
    verifiedAt = verifiedAt,
    pharmacistNotes = pharmacistNotes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun PurchaseEntity.toDomain() = Purchase(
    id = id,
    invoiceNumber = invoiceNumber,
    supplierId = supplierId,
    supplierName = supplierName,
    purchaseDate = purchaseDate,
    subtotal = subtotal,
    taxAmount = taxAmount,
    discountAmount = discountAmount,
    totalAmount = totalAmount,
    status = runCatching { PurchaseStatus.valueOf(status) }.getOrDefault(PurchaseStatus.DRAFT),
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun PurchaseItemEntity.toDomain() = PurchaseItem(
    id = id,
    purchaseId = purchaseId,
    medicineId = medicineId,
    medicineName = medicineName,
    batchNumber = batchNumber,
    expiryDate = expiryDate,
    quantity = quantity,
    unitCost = unitCost,
    sellingPrice = sellingPrice,
    lineTotal = lineTotal
)

fun SaleEntity.toDomain() = Sale(
    id = id,
    invoiceNumber = invoiceNumber,
    customerName = customerName,
    customerPhone = customerPhone,
    saleDate = saleDate,
    subtotal = subtotal,
    discountPercent = discountPercent,
    discountAmount = discountAmount,
    taxPercent = taxPercent,
    taxAmount = taxAmount,
    totalAmount = totalAmount,
    totalCogs = totalCogs,
    paymentMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.CASH),
    createdBy = createdBy,
    createdAt = createdAt
)

fun SaleItemEntity.toDomain() = SaleItem(
    id = id,
    saleId = saleId,
    medicineId = medicineId,
    medicineName = medicineName,
    batchId = batchId,
    batchNumber = batchNumber,
    quantity = quantity,
    unitPrice = unitPrice,
    unitCost = unitCost,
    lineTotal = lineTotal
)

fun StockAlertEntity.toDomain() = StockAlert(
    id = id,
    medicineId = medicineId,
    medicineName = medicineName,
    batchId = batchId,
    batchNumber = batchNumber,
    severity = runCatching { AlertSeverity.valueOf(severity) }.getOrDefault(AlertSeverity.LOW),
    currentStock = currentStock,
    threshold = threshold,
    message = message,
    isResolved = isResolved,
    createdAt = createdAt
)

fun NotificationEntity.toDomain() = AppNotification(
    id = id,
    title = title,
    message = message,
    type = runCatching { NotificationType.valueOf(type) }.getOrDefault(NotificationType.SYSTEM),
    targetRoute = targetRoute,
    isRead = isRead,
    createdAt = createdAt
)
