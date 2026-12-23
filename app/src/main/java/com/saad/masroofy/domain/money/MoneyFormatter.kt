package com.saad.masroofy.domain.money

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/**
 * Money formatting and minor-unit conversion utilities.
 * All amounts are stored as integer minor units (Long piasters for EGP: 1 EGP = 100 piasters).
 * Formats using Western/English digits and displays decimals ONLY when non-zero.
 */
object MoneyFormatter {

    private val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    private val wholeFormat = DecimalFormat("#,##0", symbols)
    private val decimalFormat = DecimalFormat("#,##0.00", symbols)

    fun formatMinor(
        amountMinor: Long,
        currencyCode: String = "EGP",
        showCurrency: Boolean = true,
        showSign: Boolean = false
    ): String {
        val absolute = abs(amountMinor)
        val piasters = absolute % 100L
        val value = absolute / 100.0
        val numberStr = if (piasters == 0L) {
            wholeFormat.format(value)
        } else {
            decimalFormat.format(value)
        }
        val sign = when {
            amountMinor < 0L -> "-"
            showSign && amountMinor > 0L -> "+"
            else -> ""
        }
        val currencyLabel = if (showCurrency) " ${currencySymbol(currencyCode)}" else ""
        return "$sign$numberStr$currencyLabel"
    }

    fun currencySymbol(currencyCode: String): String = when (currencyCode.uppercase(Locale.US)) {
        "EGP" -> "ج.م"
        "USD" -> "$"
        "EUR" -> "€"
        else -> currencyCode
    }

    fun parseToMinor(input: String): Long? {
        val cleaned = input.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        return Math.round(value * 100.0)
    }
}
