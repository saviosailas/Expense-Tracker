package com.expensetracker.app.domain.model

import java.time.YearMonth

/** One month of real spending/income. Own-account transfers are excluded. */
data class MonthlyTrendPoint(
    val month: YearMonth,
    val expenseMinor: Long,
    val incomeMinor: Long,
) {
    val netMinor: Long
        get() = incomeMinor - expenseMinor
}
