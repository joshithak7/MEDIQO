package com.example.mediqo.presentation.components

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {
    private val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
    private val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM, hh:mm a")

    fun formatCurrency(amount: Double, symbol: String = "₹"): String {
        val formatted = String.format(Locale.US, "%,.2f", amount)
        return "$symbol$formatted"
    }

    fun formatCompactCurrency(amount: Double, symbol: String = "₹"): String {
        return when {
            amount >= 100000 -> "$symbol${String.format(Locale.US, "%.1fL", amount / 100000.0)}"
            amount >= 1000 -> "$symbol${String.format(Locale.US, "%.1fK", amount / 1000.0)}"
            else -> "$symbol${String.format(Locale.US, "%.0f", amount)}"
        }
    }

    fun formatDate(isoDate: String): String {
        return runCatching {
            LocalDate.parse(isoDate).format(dateFormatter)
        }.getOrDefault(isoDate)
    }

    fun formatTimestamp(epochMillis: Long): String {
        return runCatching {
            Instant.ofEpochMilli(epochMillis)
                .atZone(ZoneId.systemDefault())
                .format(dateTimeFormatter)
        }.getOrDefault("")
    }

    fun formatPercent(value: Double): String {
        return String.format(Locale.US, "%.1f%%", value)
    }
}
