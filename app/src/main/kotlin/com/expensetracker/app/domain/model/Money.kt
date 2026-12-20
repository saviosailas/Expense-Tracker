package com.expensetracker.app.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object Money {
    private const val INR_SYMBOL = "₹"
    private val inrLocale = Locale.forLanguageTag("en-IN")

    fun parseToMinor(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            if (bd <= BigDecimal.ZERO) return null
            bd.setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2)
                .longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    /** Formats a stored minor-unit amount for display, e.g. ₹1,00,000.50 */
    fun format(minor: Long, symbol: String = INR_SYMBOL): String {
        val sign = if (minor < 0) "-" else ""
        val absMinor = abs(minor)
        val whole = (absMinor / 100)
        val frac = absMinor % 100
        val number = DecimalFormat("#,##,##0", DecimalFormatSymbols(inrLocale)).format(whole)
        return "%s%s%s.%02d".format(sign, symbol, number, frac)
    }

    /**
     * Formats raw amount input as Indian-number-grouped text while preserving
     * an in-progress decimal entry. Accepts digits and at most one decimal point.
     * (Kept for compatibility; UI uses IndianAmountVisualTransformation.)
     */
    fun formatAmountInput(raw: String): String {
        val cleaned = raw.replace(",", "").trim()
        if (cleaned.isEmpty()) return ""

        var dotSeen = false
        val intBuf = StringBuilder()
        val decBuf = StringBuilder()
        for (c in cleaned) {
            when {
                c.isDigit() -> if (dotSeen) {
                    if (decBuf.length < 2) decBuf.append(c)
                } else {
                    intBuf.append(c)
                }
                c == '.' && !dotSeen -> dotSeen = true
                else -> Unit
            }
        }

        val intDigits = intBuf.toString().trimStart('0')
        val normalizedInt = when {
            intDigits.isNotEmpty() -> intDigits
            dotSeen || decBuf.isNotEmpty() -> "0"
            intBuf.isNotEmpty() -> "0"
            else -> ""
        }

        val grouped = if (normalizedInt.isEmpty()) "" else groupIndian(normalizedInt)
        return if (dotSeen) "$grouped.${decBuf}" else grouped
    }

    /** Groups a whole-number digit string using Indian system (last 3, then 2s). */
    fun groupIndian(digits: String): String {
        if (digits.length <= 3) return digits
        val last3 = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val sb = StringBuilder()
        var i = 0
        val rem = rest.length % 2
        if (rem != 0) {
            sb.append(rest.substring(0, rem))
            i = rem
        }
        while (i < rest.length) {
            if (sb.isNotEmpty()) sb.append(',')
            sb.append(rest.substring(i, i + 2))
            i += 2
        }
        if (sb.isNotEmpty()) sb.append(',')
        sb.append(last3)
        return sb.toString()
    }
}
