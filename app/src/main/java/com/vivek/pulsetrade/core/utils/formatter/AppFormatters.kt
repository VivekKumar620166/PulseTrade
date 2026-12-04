package com.vivek.pulsetrade.core.utils.formatter

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object AppFormatters {

    fun formatUsd(value: Double): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale.US)
        when {
            abs(value) >= 1_000.0 || abs(value) >= 1.0 -> {
                formatter.minimumFractionDigits = 2
                formatter.maximumFractionDigits = 2
            }
            else -> {
                formatter.minimumFractionDigits = 4
                formatter.maximumFractionDigits = 4
            }
        }
        return formatter.format(value)
    }

    fun formatCompactUsd(value: Double): String {
        val absVal = abs(value)
        return when {
            absVal >= 1_000_000_000.0 -> String.format(Locale.US, "$%.2fB", value / 1_000_000_000.0)
            absVal >= 1_000_000.0 -> String.format(Locale.US, "$%.2fM", value / 1_000_000.0)
            absVal >= 1_000.0 -> String.format(Locale.US, "$%.1fK", value / 1_000.0)
            else -> formatUsd(value)
        }
    }

    fun formatQuantity(value: Double): String =
        String.format(Locale.US, "%.4f", value)

    fun formatDepthSize(value: Double): String =
        String.format(Locale.US, "%.2f", value)

    fun formatSignedPercent(value: Double): String {
        val sign = if (value >= 0.0) "+" else ""
        return String.format(Locale.US, "%s%.2f%%", sign, value)
    }

    fun formatSpreadBps(bps: Double): String =
        String.format(Locale.US, "%.1f bps", bps)
}
