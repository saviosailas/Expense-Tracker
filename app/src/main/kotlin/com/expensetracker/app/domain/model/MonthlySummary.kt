package com.expensetracker.app.domain.model

import java.time.YearMonth

data class CategoryTotal(
    val category: Category?,
    val totalMinor: Long,
)

data class MonthlySummary(
    val month: YearMonth,
    val totalExpenseMinor: Long,
    val totalIncomeMinor: Long,
    val netMinor: Long,
    val byCategory: List<CategoryTotal>,
)
