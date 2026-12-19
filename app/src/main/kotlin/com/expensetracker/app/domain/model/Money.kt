package com.expensetracker.app.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

object Money {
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

    fun format(minor: Long, symbol: String = "₹"): String {
        val sign = if (minor < 0) "-" else ""
        val abs = kotlin.math.abs(minor)
        val whole = abs / 100
        val frac = abs % 100
        return "%s%s%d.%02d".format(sign, symbol, whole, frac)
    }
}
