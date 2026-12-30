package com.example.mediqo.data.local

import com.example.mediqo.data.local.entity.MedicineBatchEntity
import com.example.mediqo.data.local.entity.MedicineEntity
import com.example.mediqo.data.local.entity.NotificationEntity
import com.example.mediqo.data.local.entity.PrescriptionEntity
import com.example.mediqo.data.local.entity.PurchaseEntity
import com.example.mediqo.data.local.entity.PurchaseItemEntity
import com.example.mediqo.data.local.entity.SaleEntity
import com.example.mediqo.data.local.entity.SaleItemEntity
import com.example.mediqo.data.local.entity.StockAlertEntity
import com.example.mediqo.data.local.entity.StockMovementEntity
import com.example.mediqo.data.local.entity.SupplierEntity
import com.example.mediqo.domain.model.ExtractedMedicineItem
import com.google.gson.Gson
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Seeds synthetic demonstration pharmacy records relative to the actual system date.
 * Never seeds hardcoded plaintext passwords or auth tokens.
 */
@Singleton
class DatabaseSeeder @Inject constructor(
    private val db: MediQODatabase,
    private val gson: Gson
) {
    suspend fun seedIfEmpty() {
        if (db.supplierDao().count() > 0 || db.medicineDao().count() > 0) return

        val today = LocalDate.now()
        val now = System.currentTimeMillis()
        val dayMs = TimeUnit.DAYS.toMillis(1)

        // 1. Suppliers
        val supplierIds = db.supplierDao().insertAll(
            listOf(
                SupplierEntity(
                    supplierCode = "SUP-1001",
                    businessName = "Apex MedDistributors",
                    contactPerson = "Rajesh Kulkarni",
                    phone = "+91 98450 11223",
                    email = "orders@apexmed-demo.local",
                    city = "Bengaluru",
                    state = "Karnataka",
                    address = "18 Industrial Estate, Peenya Phase 2",
                    leadTimeDays = 2,
                    paymentTerms = "Net 30",
                    isActive = true,
                    createdAt = now - 60 * dayMs,
                    updatedAt = now
                ),
                SupplierEntity(
                    supplierCode = "SUP-1002",
                    businessName = "Helix Pharma Supply",
                    contactPerson = "Meera Nair",
                    phone = "+91 98201 44556",
                    email = "supply@helixpharma-demo.local",
                    city = "Mumbai",
                    state = "Maharashtra",
                    address = "Plot 44, MIDC Andheri East",
                    leadTimeDays = 4,
                    paymentTerms = "Net 45",
                    isActive = true,
                    createdAt = now - 55 * dayMs,
                    updatedAt = now
                ),
                SupplierEntity(
                    supplierCode = "SUP-1003",
                    businessName = "Sunline Healthcare Pvt Ltd",
                    contactPerson = "Vikram Reddy",
                    phone = "+91 90001 77889",
                    email = "dispatch@sunlinehc-demo.local",
                    city = "Hyderabad",
                    state = "Telangana",
                    address = "102 Pharma Park, Kukatpally",
                    leadTimeDays = 3,
                    paymentTerms = "Net 15",
                    isActive = true,
                    createdAt = now - 40 * dayMs,
                    updatedAt = now
                ),
                SupplierEntity(
                    supplierCode = "SUP-1004",
                    businessName = "CarePlus Generics",
                    contactPerson = "Sonal Desai",
                    phone = "+91 98980 33445",
                    email = "care@careplus-demo.local",
                    city = "Ahmedabad",
                    state = "Gujarat",
                    address = "7B GIDC Vatva",
                    leadTimeDays = 5,
                    paymentTerms = "Advance 50%",
                    isActive = false,
                    createdAt = now - 90 * dayMs,
                    updatedAt = now
                )
            )
        )
        val s1 = supplierIds[0]
        val s2 = supplierIds[1]
        val s3 = supplierIds[2]

        // 2. Medicines
        val medEntities = listOf(
            MedicineEntity(name = "Paracetamol 500mg", genericName = "Acetaminophen", category = "Analgesic", manufacturer = "MediCore Labs", sku = "MED-001", unit = "Strip (15)", supplierId = s1, minStockThreshold = 40, purchasePrice = 18.0, sellingPrice = 30.0, gstPercent = 12.0, description = "Fever and mild-to-moderate pain relief.", createdAt = now - 60 * dayMs),
            MedicineEntity(name = "Amoxicillin 500mg", genericName = "Amoxicillin Trihydrate", category = "Antibiotic", manufacturer = "Zenith Pharma", sku = "MED-002", unit = "Strip (10)", supplierId = s2, minStockThreshold = 30, purchasePrice = 54.0, sellingPrice = 89.0, gstPercent = 12.0, description = "Broad-spectrum beta-lactam antibiotic.", createdAt = now - 58 * dayMs),
            MedicineEntity(name = "Azithromycin 500mg", genericName = "Azithromycin Dihydrate", category = "Antibiotic", manufacturer = "Novacare Bio", sku = "MED-003", unit = "Strip (5)", supplierId = s2, minStockThreshold = 25, purchasePrice = 62.0, sellingPrice = 112.0, gstPercent = 12.0, description = "Macrolide antibiotic for respiratory infections.", createdAt = now - 56 * dayMs),
            MedicineEntity(name = "Cetirizine 10mg", genericName = "Cetirizine HCl", category = "Antihistamine", manufacturer = "AllerFree Co", sku = "MED-004", unit = "Strip (10)", supplierId = s1, minStockThreshold = 35, purchasePrice = 12.0, sellingPrice = 24.0, gstPercent = 12.0, description = "Non-drowsy allergy symptom relief.", createdAt = now - 50 * dayMs),
            MedicineEntity(name = "Pantoprazole 40mg", genericName = "Pantoprazole Sodium", category = "Gastro", manufacturer = "DigestWell", sku = "MED-005", unit = "Strip (10)", supplierId = s3, minStockThreshold = 30, purchasePrice = 42.0, sellingPrice = 78.0, gstPercent = 12.0, description = "Proton pump inhibitor for acidity and GERD.", createdAt = now - 48 * dayMs),
            MedicineEntity(name = "Metformin 500mg SR", genericName = "Metformin HCl", category = "Diabetes", manufacturer = "GlucoShield", sku = "MED-006", unit = "Strip (15)", supplierId = s3, minStockThreshold = 50, purchasePrice = 26.0, sellingPrice = 48.0, gstPercent = 5.0, description = "Sustained-release anti-diabetic therapy.", createdAt = now - 46 * dayMs),
            MedicineEntity(name = "Atorvastatin 10mg", genericName = "Atorvastatin Calcium", category = "Cardiac", manufacturer = "CardioPrime", sku = "MED-007", unit = "Strip (10)", supplierId = s2, minStockThreshold = 25, purchasePrice = 38.0, sellingPrice = 72.0, gstPercent = 12.0, description = "Lipid-lowering statin medication.", createdAt = now - 44 * dayMs),
            MedicineEntity(name = "ORS Hydration Pack", genericName = "Oral Rehydration Salts", category = "Wellness", manufacturer = "HydraLife", sku = "MED-008", unit = "Sachet", supplierId = s1, minStockThreshold = 60, purchasePrice = 11.0, sellingPrice = 21.0, gstPercent = 5.0, description = "WHO-formula electrolyte replenishment.", createdAt = now - 42 * dayMs),
            MedicineEntity(name = "Vitamin D3 60K", genericName = "Cholecalciferol", category = "Supplements", manufacturer = "VitalRise", sku = "MED-009", unit = "Strip (4)", supplierId = s3, minStockThreshold = 20, purchasePrice = 68.0, sellingPrice = 125.0, gstPercent = 12.0, description = "Weekly Vitamin D3 supplementation.", createdAt = now - 40 * dayMs),
            MedicineEntity(name = "Salbutamol Inhaler", genericName = "Salbutamol Sulphate", category = "Respiratory", manufacturer = "AeroMed", sku = "MED-010", unit = "Inhaler", supplierId = s2, minStockThreshold = 15, purchasePrice = 95.0, sellingPrice = 155.0, gstPercent = 5.0, description = "Metered-dose bronchodilator inhaler.", createdAt = now - 38 * dayMs),
            MedicineEntity(name = "Ibuprofen 400mg", genericName = "Ibuprofen", category = "Analgesic", manufacturer = "MediCore Labs", sku = "MED-011", unit = "Strip (15)", supplierId = s1, minStockThreshold = 30, purchasePrice = 22.0, sellingPrice = 39.0, gstPercent = 12.0, description = "NSAID anti-inflammatory relief.", createdAt = now - 36 * dayMs),
            MedicineEntity(name = "Losartan 50mg", genericName = "Losartan Potassium", category = "Cardiac", manufacturer = "CardioPrime", sku = "MED-012", unit = "Strip (10)", supplierId = s3, minStockThreshold = 25, purchasePrice = 34.0, sellingPrice = 64.0, gstPercent = 12.0, description = "Angiotensin receptor blocker for hypertension.", createdAt = now - 34 * dayMs)
        )
        val medIds = db.medicineDao().insertAll(medEntities)
        val m = { index: Int -> medIds[index] }

        // 3. Batches spanning EXPIRED, ≤30, ≤60, ≤90, and SAFE relative to LocalDate.now()
        val batchEntities = listOf(
            // Paracetamol: safe + expiring in 22 days
            MedicineBatchEntity(medicineId = m(0), batchNumber = "PCM-26A", expiryDate = today.plusDays(280).toString(), quantity = 120, purchasePrice = 18.0, sellingPrice = 30.0, supplierId = s1),
            MedicineBatchEntity(medicineId = m(0), batchNumber = "PCM-25X", expiryDate = today.plusDays(22).toString(), quantity = 18, purchasePrice = 17.5, sellingPrice = 30.0, supplierId = s1),
            // Amoxicillin: critically low (8 left) + expired batch separated from saleable
            MedicineBatchEntity(medicineId = m(1), batchNumber = "AMX-26B", expiryDate = today.plusDays(195).toString(), quantity = 8, purchasePrice = 54.0, sellingPrice = 89.0, supplierId = s2),
            MedicineBatchEntity(medicineId = m(1), batchNumber = "AMX-24Z", expiryDate = today.minusDays(14).toString(), quantity = 12, purchasePrice = 52.0, sellingPrice = 85.0, supplierId = s2, isQuarantined = true),
            // Azithromycin: low stock (14 left) + 45-day expiry
            MedicineBatchEntity(medicineId = m(2), batchNumber = "AZI-26C", expiryDate = today.plusDays(48).toString(), quantity = 14, purchasePrice = 62.0, sellingPrice = 112.0, supplierId = s2),
            // Cetirizine: healthy + 75-day expiry
            MedicineBatchEntity(medicineId = m(3), batchNumber = "CET-26D", expiryDate = today.plusDays(320).toString(), quantity = 95, purchasePrice = 12.0, sellingPrice = 24.0, supplierId = s1),
            MedicineBatchEntity(medicineId = m(3), batchNumber = "CET-25Q", expiryDate = today.plusDays(75).toString(), quantity = 24, purchasePrice = 12.0, sellingPrice = 24.0, supplierId = s1),
            // Pantoprazole: healthy
            MedicineBatchEntity(medicineId = m(4), batchNumber = "PAN-26E", expiryDate = today.plusDays(250).toString(), quantity = 74, purchasePrice = 42.0, sellingPrice = 78.0, supplierId = s3),
            // Metformin: low stock (22 vs 50)
            MedicineBatchEntity(medicineId = m(5), batchNumber = "MET-26F", expiryDate = today.plusDays(210).toString(), quantity = 22, purchasePrice = 26.0, sellingPrice = 48.0, supplierId = s3),
            // Atorvastatin: expiring in 18 days + safe
            MedicineBatchEntity(medicineId = m(6), batchNumber = "ATR-25M", expiryDate = today.plusDays(18).toString(), quantity = 16, purchasePrice = 38.0, sellingPrice = 72.0, supplierId = s2),
            MedicineBatchEntity(medicineId = m(6), batchNumber = "ATR-26G", expiryDate = today.plusDays(300).toString(), quantity = 48, purchasePrice = 38.0, sellingPrice = 72.0, supplierId = s2),
            // ORS: expired batch + healthy batch
            MedicineBatchEntity(medicineId = m(7), batchNumber = "ORS-24E", expiryDate = today.minusDays(5).toString(), quantity = 20, purchasePrice = 10.5, sellingPrice = 20.0, supplierId = s1),
            MedicineBatchEntity(medicineId = m(7), batchNumber = "ORS-26H", expiryDate = today.plusDays(180).toString(), quantity = 140, purchasePrice = 11.0, sellingPrice = 21.0, supplierId = s1),
            // Vitamin D3: critical (4 left)
            MedicineBatchEntity(medicineId = m(8), batchNumber = "VD3-26J", expiryDate = today.plusDays(145).toString(), quantity = 4, purchasePrice = 68.0, sellingPrice = 125.0, supplierId = s3),
            // Salbutamol: safe + 55-day expiry
            MedicineBatchEntity(medicineId = m(9), batchNumber = "SLB-26K", expiryDate = today.plusDays(55).toString(), quantity = 6, purchasePrice = 95.0, sellingPrice = 155.0, supplierId = s2),
            MedicineBatchEntity(medicineId = m(9), batchNumber = "SLB-26L", expiryDate = today.plusDays(330).toString(), quantity = 20, purchasePrice = 95.0, sellingPrice = 155.0, supplierId = s2),
            // Ibuprofen: healthy + 82-day expiry
            MedicineBatchEntity(medicineId = m(10), batchNumber = "IBU-26N", expiryDate = today.plusDays(82).toString(), quantity = 52, purchasePrice = 22.0, sellingPrice = 39.0, supplierId = s1),
            // Losartan: safe
            MedicineBatchEntity(medicineId = m(11), batchNumber = "LOS-26P", expiryDate = today.plusDays(275).toString(), quantity = 60, purchasePrice = 34.0, sellingPrice = 64.0, supplierId = s3)
        )
        val batchIds = db.medicineBatchDao().insertAll(batchEntities)

        // 4. Purchases
        val p1Id = db.purchaseDao().insertPurchase(
            PurchaseEntity(
                invoiceNumber = "PO-2026-101",
                supplierId = s1,
                supplierName = "Apex MedDistributors",
                purchaseDate = today.minusDays(12).toString(),
                subtotal = 4150.0,
                taxAmount = 498.0,
                discountAmount = 150.0,
                totalAmount = 4498.0,
                status = "CONFIRMED",
                notes = "Monthly analgesic & hydration restock.",
                createdAt = now - 12 * dayMs,
                updatedAt = now - 12 * dayMs
            )
        )
        db.purchaseDao().insertItems(
            listOf(
                PurchaseItemEntity(purchaseId = p1Id, medicineId = m(0), medicineName = "Paracetamol 500mg", batchNumber = "PCM-26A", expiryDate = today.plusDays(280).toString(), quantity = 100, unitCost = 18.0, sellingPrice = 30.0, lineTotal = 1800.0),
                PurchaseItemEntity(purchaseId = p1Id, medicineId = m(3), medicineName = "Cetirizine 10mg", batchNumber = "CET-26D", expiryDate = today.plusDays(320).toString(), quantity = 80, unitCost = 12.0, sellingPrice = 24.0, lineTotal = 960.0),
                PurchaseItemEntity(purchaseId = p1Id, medicineId = m(7), medicineName = "ORS Hydration Pack", batchNumber = "ORS-26H", expiryDate = today.plusDays(180).toString(), quantity = 126, unitCost = 11.0, sellingPrice = 21.0, lineTotal = 1386.0)
            )
        )
        val p2Id = db.purchaseDao().insertPurchase(
            PurchaseEntity(
                invoiceNumber = "PO-2026-102",
                supplierId = s2,
                supplierName = "Helix Pharma Supply",
                purchaseDate = today.minusDays(6).toString(),
                subtotal = 3724.0,
                taxAmount = 446.88,
                discountAmount = 0.0,
                totalAmount = 4170.88,
                status = "CONFIRMED",
                notes = "Cardiac and respiratory replenishment.",
                createdAt = now - 6 * dayMs,
                updatedAt = now - 6 * dayMs
            )
        )
        db.purchaseDao().insertItems(
            listOf(
                PurchaseItemEntity(purchaseId = p2Id, medicineId = m(6), medicineName = "Atorvastatin 10mg", batchNumber = "ATR-26G", expiryDate = today.plusDays(300).toString(), quantity = 48, unitCost = 38.0, sellingPrice = 72.0, lineTotal = 1824.0),
                PurchaseItemEntity(purchaseId = p2Id, medicineId = m(9), medicineName = "Salbutamol Inhaler", batchNumber = "SLB-26L", expiryDate = today.plusDays(330).toString(), quantity = 20, unitCost = 95.0, sellingPrice = 155.0, lineTotal = 1900.0)
            )
        )

        // 5. Sales spanning the last 30 days for rich dashboard & analytics charts
        data class SeedSale(
            val daysAgo: Long,
            val inv: String,
            val customer: String,
            val method: String,
            val lineItems: List<Triple<Int, Int, Int>> // medIdx, batchIdx, qty
        )
        val seedSales = listOf(
            SeedSale(0, "INV-2026-210", "Aarav Mehta", "UPI", listOf(Triple(0, 0, 4), Triple(4, 7, 2), Triple(8, 13, 2))),
            SeedSale(0, "INV-2026-209", "Priya Sharma", "CARD", listOf(Triple(1, 2, 2), Triple(3, 5, 3), Triple(7, 12, 5))),
            SeedSale(1, "INV-2026-208", "Karthik Iyer", "CASH", listOf(Triple(5, 8, 4), Triple(6, 10, 3))),
            SeedSale(2, "INV-2026-207", "Neha Verma", "UPI", listOf(Triple(2, 4, 3), Triple(0, 0, 5))),
            SeedSale(3, "INV-2026-206", "Rohan Das", "CARD", listOf(Triple(9, 15, 2), Triple(10, 16, 4))),
            SeedSale(4, "INV-2026-205", "Divya Menon", "CASH", listOf(Triple(11, 17, 5), Triple(4, 7, 3))),
            SeedSale(5, "INV-2026-204", "Siddharth Jain", "UPI", listOf(Triple(6, 10, 4), Triple(8, 13, 3))),
            SeedSale(6, "INV-2026-203", "Anjali Nair", "CASH", listOf(Triple(0, 0, 6), Triple(3, 5, 4), Triple(7, 12, 8))),
            SeedSale(11, "INV-2026-202", "Suresh Babu", "UPI", listOf(Triple(1, 2, 5), Triple(5, 8, 4), Triple(11, 17, 3))),
            SeedSale(17, "INV-2026-201", "Kavita Rao", "CARD", listOf(Triple(2, 4, 4), Triple(9, 15, 3), Triple(4, 7, 4))),
            SeedSale(25, "INV-2026-200", "Deepak Joshi", "UPI", listOf(Triple(6, 10, 6), Triple(10, 16, 5), Triple(0, 0, 10)))
        )
        seedSales.forEach { ss ->
            val subtotal = ss.lineItems.sumOf { (medIdx, _, qty) -> medEntities[medIdx].sellingPrice * qty }
            val cogs = ss.lineItems.sumOf { (medIdx, _, qty) -> medEntities[medIdx].purchasePrice * qty }
            val taxPct = 12.0
            val taxAmt = subtotal * 0.12
            val totalAmt = subtotal + taxAmt
            val saleId = db.saleDao().insertSale(
                SaleEntity(
                    invoiceNumber = ss.inv,
                    customerName = ss.customer,
                    customerPhone = "",
                    saleDate = today.minusDays(ss.daysAgo).toString(),
                    subtotal = subtotal,
                    discountPercent = 0.0,
                    discountAmount = 0.0,
                    taxPercent = taxPct,
                    taxAmount = taxAmt,
                    totalAmount = totalAmt,
                    totalCogs = cogs,
                    paymentMethod = ss.method,
                    createdBy = "MediQO Demo",
                    createdAt = now - ss.daysAgo * dayMs - TimeUnit.HOURS.toMillis(2)
                )
            )
            val saleItems = ss.lineItems.map { (medIdx, batchIdx, qty) ->
                val med = medEntities[medIdx]
                val batch = batchEntities[batchIdx]
                SaleItemEntity(
                    saleId = saleId,
                    medicineId = medIds[medIdx],
                    medicineName = med.name,
                    batchId = batchIds[batchIdx],
                    batchNumber = batch.batchNumber,
                    quantity = qty,
                    unitPrice = med.sellingPrice,
                    unitCost = med.purchasePrice,
                    lineTotal = med.sellingPrice * qty
                )
            }
            db.saleDao().insertItems(saleItems)
        }

        // 6. Stock movements
        db.stockMovementDao().insertAll(
            listOf(
                StockMovementEntity(medicineId = m(0), medicineName = "Paracetamol 500mg", batchId = batchIds[0], batchNumber = "PCM-26A", movementType = "PURCHASE_IN", quantityChange = 100, referenceType = "PURCHASE", referenceId = "PO-2026-101", notes = "Apex MedDistributors receipt", createdAt = now - 12 * dayMs),
                StockMovementEntity(medicineId = m(3), medicineName = "Cetirizine 10mg", batchId = batchIds[5], batchNumber = "CET-26D", movementType = "PURCHASE_IN", quantityChange = 80, referenceType = "PURCHASE", referenceId = "PO-2026-101", notes = "Apex MedDistributors receipt", createdAt = now - 12 * dayMs),
                StockMovementEntity(medicineId = m(6), medicineName = "Atorvastatin 10mg", batchId = batchIds[10], batchNumber = "ATR-26G", movementType = "PURCHASE_IN", quantityChange = 48, referenceType = "PURCHASE", referenceId = "PO-2026-102", notes = "Helix Pharma receipt", createdAt = now - 6 * dayMs),
                StockMovementEntity(medicineId = m(1), medicineName = "Amoxicillin 500mg", batchId = batchIds[3], batchNumber = "AMX-24Z", movementType = "EXPIRED_WRITE_OFF", quantityChange = -12, referenceType = "EXPIRY", referenceId = "AMX-24Z", notes = "Quarantined expired batch", createdAt = now - 3 * dayMs),
                StockMovementEntity(medicineId = m(0), medicineName = "Paracetamol 500mg", batchId = batchIds[0], batchNumber = "PCM-26A", movementType = "SALE_OUT", quantityChange = -4, referenceType = "SALE", referenceId = "INV-2026-210", notes = "Sold to Aarav Mehta", createdAt = now - TimeUnit.HOURS.toMillis(2))
            )
        )

        // 7. Synthetic sample prescriptions (explicitly marked SYNTHETIC DEMO)
        db.prescriptionDao().insertAll(
            listOf(
                PrescriptionEntity(
                    prescriptionCode = "RX-DEMO-001",
                    patientName = "Synthetic Patient A",
                    doctorName = "Dr. R. Subramanian (Demo)",
                    fileType = "TEXT",
                    rawOcrText = "Rx\n1. Tab Paracetamol 500mg - 1-0-1 x 5 days\n2. Tab Cetirizine 10mg - 0-0-1 x 3 days\n3. ORS Hydration Pack - Twice daily x 3 days",
                    extractedItemsJson = gson.toJson(
                        listOf(
                            ExtractedMedicineItem("Paracetamol 500mg", "500mg", "Twice daily (1-0-1)", "5 days", "10 tabs"),
                            ExtractedMedicineItem("Cetirizine 10mg", "10mg", "Once nightly (0-0-1)", "3 days", "3 tabs"),
                            ExtractedMedicineItem("ORS Hydration Pack", "1 sachet", "Twice daily", "3 days", "6 sachets")
                        )
                    ),
                    status = "PENDING_REVIEW",
                    pharmacistNotes = "Synthetic demo record awaiting pharmacist verification.",
                    createdAt = now - TimeUnit.HOURS.toMillis(5),
                    updatedAt = now - TimeUnit.HOURS.toMillis(5)
                ),
                PrescriptionEntity(
                    prescriptionCode = "RX-DEMO-002",
                    patientName = "Synthetic Patient B",
                    doctorName = "Dr. S. Kapoor (Demo)",
                    fileType = "TEXT",
                    rawOcrText = "Rx\n1. Cap Amoxicillin 500mg - 1-1-1 x 5 days\n2. Tab Pantoprazole 40mg - 1-0-0 before food x 7 days",
                    extractedItemsJson = gson.toJson(
                        listOf(
                            ExtractedMedicineItem("Amoxicillin 500mg", "500mg", "Thrice daily (1-1-1)", "5 days", "15 caps"),
                            ExtractedMedicineItem("Pantoprazole 40mg", "40mg", "Once daily before food", "7 days", "7 tabs")
                        )
                    ),
                    status = "VERIFIED",
                    verifiedBy = "Demo Pharmacist",
                    verifiedAt = now - dayMs,
                    pharmacistNotes = "Verified against dosage chart.",
                    createdAt = now - 2 * dayMs,
                    updatedAt = now - dayMs
                )
            )
        )

        // 8. Alerts
        db.stockAlertDao().insertAll(
            listOf(
                StockAlertEntity(medicineId = m(8), medicineName = "Vitamin D3 60K", batchId = batchIds[13], batchNumber = "VD3-26J", severity = "CRITICAL", currentStock = 4, threshold = 20, message = "Critical shortage: only 4 strip(s) remaining (min 20).", createdAt = now - TimeUnit.HOURS.toMillis(6)),
                StockAlertEntity(medicineId = m(1), medicineName = "Amoxicillin 500mg", batchId = batchIds[2], batchNumber = "AMX-26B", severity = "CRITICAL", currentStock = 8, threshold = 30, message = "Critical shortage: only 8 strip(s) saleable (min 30).", createdAt = now - TimeUnit.HOURS.toMillis(4)),
                StockAlertEntity(medicineId = m(2), medicineName = "Azithromycin 500mg", batchId = batchIds[4], batchNumber = "AZI-26C", severity = "LOW", currentStock = 14, threshold = 25, message = "Below minimum stock threshold (14 / 25).", createdAt = now - dayMs),
                StockAlertEntity(medicineId = m(6), medicineName = "Atorvastatin 10mg", batchId = batchIds[9], batchNumber = "ATR-25M", severity = "EXPIRY_URGENT", currentStock = 16, threshold = 30, message = "Batch ATR-25M expires in 18 days.", createdAt = now - dayMs)
            )
        )

        // 9. Notifications
        db.notificationDao().insertAll(
            listOf(
                NotificationEntity(title = "Critical Stock: Vitamin D3 60K", message = "Only 4 strips left. Review reorder suggestions in StockPulse.", type = "LOW_STOCK", targetRoute = "lowstock/critical", createdAt = now - TimeUnit.HOURS.toMillis(2)),
                NotificationEntity(title = "2 Expired Batches Isolated", message = "AMX-24Z and ORS-24E are excluded from saleable stock.", type = "EXPIRY", targetRoute = "expiry/expired", createdAt = now - TimeUnit.HOURS.toMillis(4)),
                NotificationEntity(title = "Prescription Pending Review", message = "RX-DEMO-001 requires mandatory pharmacist verification.", type = "PRESCRIPTION", targetRoute = "prescription/review/1", createdAt = now - TimeUnit.HOURS.toMillis(5)),
                NotificationEntity(title = "Purchase PO-2026-102 Confirmed", message = "Helix Pharma Supply receipt added to inventory.", type = "PURCHASE", targetRoute = "purchase/history", isRead = true, createdAt = now - 6 * dayMs)
            )
        )
    }
}
