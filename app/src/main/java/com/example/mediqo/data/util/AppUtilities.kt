package com.example.mediqo.data.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.mediqo.domain.model.AnalyticsSummary
import com.example.mediqo.domain.model.ExportFormat
import com.example.mediqo.domain.model.ExtractedMedicineItem
import com.example.mediqo.domain.model.PharmacyProfile
import com.example.mediqo.domain.model.SaleWithItems
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.math.min

/**
 * Cryptographic salted password hashing (PBKDF2WithHmacSHA256) for local offline accounts.
 */
object PasswordHasher {
    private const val ITERATIONS = 12000
    private const val KEY_LENGTH_BITS = 256
    private val random = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hash(password: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        return Base64.encodeToString(derived, Base64.NO_WRAP)
    }

    fun verify(password: String, saltBase64: String, expectedHash: String): Boolean {
        val computed = hash(password, saltBase64)
        return constantTimeEquals(computed, expectedHash)
    }

    fun generateSessionToken(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun generateVerificationCode(): String {
        return (100000 + random.nextInt(900000)).toString()
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].code xor b[i].code)
        return diff == 0
    }
}

/**
 * Heuristic parser extracting medicine name, dosage, frequency, and duration from OCR output.
 * Always treated as a draft requiring pharmacist verification.
 */
object PrescriptionOcrParser {
    private val dosageRegex = Regex("(\\d+(?:\\.\\d+)?\\s*(?:mg|ml|mcg|g|iu|%|tab|cap|sachet))", RegexOption.IGNORE_CASE)
    private val frequencyRegex = Regex("((?:1-0-1|1-1-1|0-0-1|1-0-0|0-1-0|0-1-1|1-1-0)|once\\s+daily|twice\\s+daily|thrice\\s+daily|od|bd|tds|tid|bid|sos|nightly)", RegexOption.IGNORE_CASE)
    private val durationRegex = Regex("((?:x|for)\\s*\\d+\\s*(?:day|days|week|weeks|month|months)|\\d+\\s*(?:day|days|week|weeks))", RegexOption.IGNORE_CASE)
    private val ignorePrefixes = listOf("rx", "dr.", "patient", "date", "age", "clinic", "hospital", "signature", "phone", "address", "note:")

    fun parse(rawText: String): List<ExtractedMedicineItem> {
        if (rawText.isBlank()) return emptyList()
        val lines = rawText.lines().map { it.trim() }.filter { it.length >= 3 }
        val results = mutableListOf<ExtractedMedicineItem>()

        for (line in lines) {
            val lower = line.lowercase()
            if (ignorePrefixes.any { lower.startsWith(it) && line.length < 48 }) continue

            val cleaned = line.replace(Regex("^\\d+[.)\\-]\\s*"), "").trim()
            if (cleaned.isBlank()) continue

            val looksLikeMedicine = dosageRegex.containsMatchIn(cleaned) ||
                frequencyRegex.containsMatchIn(cleaned) ||
                lower.startsWith("tab ") || lower.startsWith("cap ") || lower.startsWith("syp ") || lower.startsWith("inj ")

            if (looksLikeMedicine) {
                val dosage = dosageRegex.find(cleaned)?.value?.trim().orEmpty()
                val freq = frequencyRegex.find(cleaned)?.value?.trim().orEmpty()
                val duration = durationRegex.find(cleaned)?.value?.removePrefix("x")?.removePrefix("for")?.trim().orEmpty()
                val name = cleaned
                    .replace(Regex("^(?:tab|cap|syp|inj|tablet|capsule|syrup)\\.?\\s+", RegexOption.IGNORE_CASE), "")
                    .split(" - ", "-", ",", "–").firstOrNull()?.trim().orEmpty()
                    .ifBlank { cleaned }

                results.add(
                    ExtractedMedicineItem(
                        name = name,
                        dosage = dosage.ifBlank { "Verify" },
                        frequency = freq.ifBlank { "Verify" },
                        duration = duration.ifBlank { "Verify" }
                    )
                )
            }
        }
        return results
    }

    fun preprocessBitmap(source: Bitmap, maxDimension: Int = 1600): Bitmap {
        val w = source.width
        val h = source.height
        val scale = min(1f, maxDimension.toFloat() / maxOf(w, h).coerceAtLeast(1))
        val targetW = (w * scale).toInt().coerceAtLeast(1)
        val targetH = (h * scale).toInt().coerceAtLeast(1)
        val resized = if (scale < 1f) Bitmap.createScaledBitmap(source, targetW, targetH, true) else source
        // Light grayscale contrast boost improves printed prescription recognition
        val output = Bitmap.createBitmap(resized.width, resized.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint().apply {
            colorFilter = android.graphics.ColorMatrixColorFilter(
                android.graphics.ColorMatrix().apply {
                    setSaturation(0f)
                    val contrast = 1.25f
                    val translate = (-0.5f * contrast + 0.5f) * 255f
                    postConcat(
                        android.graphics.ColorMatrix(
                            floatArrayOf(
                                contrast, 0f, 0f, 0f, translate,
                                0f, contrast, 0f, 0f, translate,
                                0f, 0f, contrast, 0f, translate,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                }
            )
        }
        canvas.drawBitmap(resized, 0f, 0f, paint)
        return output
    }

    fun renderPdfFirstPage(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }.getOrNull()
    }
}

/**
 * Generates real PDF invoices, CSV, Excel-compatible (.xls), and PDF analytics reports,
 * writing them inside cacheDir/exports and sharing securely via FileProvider.
 */
object InvoiceAndReportExporter {
    private fun exportsDir(context: Context): File {
        return File(context.cacheDir, "exports").apply { mkdirs() }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun generateInvoicePdf(
        context: Context,
        saleWithItems: SaleWithItems,
        profile: PharmacyProfile,
        currencySymbol: String = "₹"
    ): Result<File> = runCatching {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas
        val titlePaint = Paint().apply { color = Color.parseColor("#30205E"); textSize = 20f; isFakeBoldText = true }
        val headerPaint = Paint().apply { color = Color.parseColor("#7650D8"); textSize = 12f; isFakeBoldText = true }
        val bodyPaint = Paint().apply { color = Color.parseColor("#1F1937"); textSize = 11f }
        val mutedPaint = Paint().apply { color = Color.parseColor("#6B6582"); textSize = 10f }

        var y = 50f
        canvas.drawText(profile.pharmacyName, 40f, y, titlePaint); y += 18f
        canvas.drawText("${profile.address} | DL: ${profile.drugLicenseNo}", 40f, y, mutedPaint); y += 14f
        canvas.drawText("GST: ${profile.gstNumber} | Phone: ${profile.phone}", 40f, y, mutedPaint); y += 26f

        val sale = saleWithItems.sale
        canvas.drawText("TAX INVOICE: ${sale.invoiceNumber}", 40f, y, headerPaint)
        canvas.drawText("Date: ${sale.saleDate}", 420f, y, bodyPaint); y += 18f
        canvas.drawText("Customer: ${sale.customerName} ${if (sale.customerPhone.isNotBlank()) "(${sale.customerPhone})" else ""}", 40f, y, bodyPaint)
        canvas.drawText("Payment: ${sale.paymentMethod.label}", 420f, y, bodyPaint); y += 26f

        canvas.drawText("Medicine", 40f, y, headerPaint)
        canvas.drawText("Batch", 230f, y, headerPaint)
        canvas.drawText("Qty", 330f, y, headerPaint)
        canvas.drawText("Rate", 390f, y, headerPaint)
        canvas.drawText("Amount", 480f, y, headerPaint); y += 16f

        for (item in saleWithItems.items) {
            if (y > 760f) break
            canvas.drawText(item.medicineName.take(28), 40f, y, bodyPaint)
            canvas.drawText(item.batchNumber, 230f, y, bodyPaint)
            canvas.drawText(item.quantity.toString(), 330f, y, bodyPaint)
            canvas.drawText("$currencySymbol${"%.2f".format(item.unitPrice)}", 390f, y, bodyPaint)
            canvas.drawText("$currencySymbol${"%.2f".format(item.lineTotal)}", 480f, y, bodyPaint)
            y += 18f
        }
        y += 16f
        canvas.drawText("Subtotal: $currencySymbol${"%.2f".format(sale.subtotal)}", 390f, y, bodyPaint); y += 16f
        canvas.drawText("Discount (${"%.1f".format(sale.discountPercent)}%): -$currencySymbol${"%.2f".format(sale.discountAmount)}", 390f, y, bodyPaint); y += 16f
        canvas.drawText("Tax (${"%.1f".format(sale.taxPercent)}%): $currencySymbol${"%.2f".format(sale.taxAmount)}", 390f, y, bodyPaint); y += 20f
        canvas.drawText("TOTAL: $currencySymbol${"%.2f".format(sale.totalAmount)}", 390f, y, titlePaint); y += 34f
        canvas.drawText("Generated by MEDIQO - Smart Pharmacy. Smarter Management.", 40f, y, mutedPaint)

        pdf.finishPage(page)
        val outFile = File(exportsDir(context), "${sale.invoiceNumber}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        outFile
    }

    fun exportAnalyticsReport(
        context: Context,
        summary: AnalyticsSummary,
        profile: PharmacyProfile,
        format: ExportFormat,
        currencySymbol: String = "₹"
    ): Result<File> = runCatching {
        val filename = "mediqo_analytics_${System.currentTimeMillis()}.${format.extension}"
        val outFile = File(exportsDir(context), filename)
        when (format) {
            ExportFormat.CSV, ExportFormat.EXCEL -> {
                val sep = if (format == ExportFormat.EXCEL) "\t" else ","
                val sb = StringBuilder()
                sb.appendLine("MEDIQO Analytics Report$sep${profile.pharmacyName}")
                sb.appendLine("Metric${sep}Value")
                val p = summary.profitBreakdown
                sb.appendLine("Total Revenue${sep}$currencySymbol${"%.2f".format(p.totalRevenue)}")
                sb.appendLine("Cost of Goods Sold (COGS)${sep}$currencySymbol${"%.2f".format(p.totalCogs)}")
                sb.appendLine("Gross Profit (Revenue - COGS)${sep}$currencySymbol${"%.2f".format(p.grossProfit)}")
                sb.appendLine("Gross Profit Margin${sep}${"%.2f".format(p.grossMarginPercent)}%")
                sb.appendLine("Invoices${sep}${p.invoiceCount}")
                sb.appendLine("Average Invoice Value${sep}$currencySymbol${"%.2f".format(p.averageInvoiceValue)}")
                sb.appendLine("Inventory Valuation${sep}$currencySymbol${"%.2f".format(p.inventoryValuation)}")
                sb.appendLine("Expired Stock Value${sep}$currencySymbol${"%.2f".format(p.expiredStockValue)}")
                sb.appendLine()
                sb.appendLine("Medicine${sep}Category${sep}Units Sold${sep}Revenue${sep}COGS${sep}Gross Profit")
                summary.topMedicines.forEach { m ->
                    val safeName = m.medicineName.replace(sep, " ")
                    sb.appendLine("$safeName$sep${m.category}$sep${m.unitsSold}$sep${"%.2f".format(m.revenue)}$sep${"%.2f".format(m.cogs)}$sep${"%.2f".format(m.grossProfit)}")
                }
                outFile.writeText(sb.toString(), Charsets.UTF_8)
            }
            ExportFormat.PDF -> {
                val pdf = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                val title = Paint().apply { color = Color.parseColor("#30205E"); textSize = 18f; isFakeBoldText = true }
                val head = Paint().apply { color = Color.parseColor("#7650D8"); textSize = 12f; isFakeBoldText = true }
                val body = Paint().apply { color = Color.parseColor("#1F1937"); textSize = 11f }
                var y = 48f
                canvas.drawText("MEDIQO ProfitVision Report", 40f, y, title); y += 20f
                canvas.drawText(profile.pharmacyName, 40f, y, head); y += 24f
                val p = summary.profitBreakdown
                val rows = listOf(
                    "Total Revenue: $currencySymbol${"%.2f".format(p.totalRevenue)}",
                    "COGS: $currencySymbol${"%.2f".format(p.totalCogs)}",
                    "Gross Profit (Revenue - COGS): $currencySymbol${"%.2f".format(p.grossProfit)}",
                    "Gross Margin: ${"%.1f".format(p.grossMarginPercent)}%",
                    "Invoices: ${p.invoiceCount}  |  Avg Invoice: $currencySymbol${"%.2f".format(p.averageInvoiceValue)}",
                    "Inventory Valuation: $currencySymbol${"%.2f".format(p.inventoryValuation)}",
                    "Expired Stock Value: $currencySymbol${"%.2f".format(p.expiredStockValue)}"
                )
                rows.forEach { canvas.drawText(it, 40f, y, body); y += 18f }
                y += 14f
                canvas.drawText("Top Medicines", 40f, y, head); y += 18f
                summary.topMedicines.take(12).forEach { m ->
                    canvas.drawText("${m.medicineName.take(26)} | ${m.unitsSold} sold | Rev $currencySymbol${"%.0f".format(m.revenue)} | GP $currencySymbol${"%.0f".format(m.grossProfit)}", 40f, y, body)
                    y += 16f
                }
                pdf.finishPage(page)
                FileOutputStream(outFile).use { pdf.writeTo(it) }
                pdf.close()
            }
        }
        outFile
    }
}
