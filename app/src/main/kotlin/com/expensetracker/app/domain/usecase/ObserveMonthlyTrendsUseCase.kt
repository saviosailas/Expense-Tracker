package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.model.MonthlyTrendPoint
import com.expensetracker.app.domain.model.TransactionType
import com.expensetracker.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.YearMonth

/** Observes monthly spending/income totals from the full transaction history. */
class ObserveMonthlyTrendsUseCase(
    private val repository: TransactionRepository,
) {
    /**
     * @param months number of recent months, or null for all available data.
     * Own-account transfers are excluded from both totals.
     */
    operator fun invoke(months: Int? = 6): Flow<List<MonthlyTrendPoint>> =
        repository.observeTransactions().map { transactions ->
            val current = YearMonth.now()
            val start = when {
                months == null -> transactions.minOfOrNull { YearMonth.from(it.occurredAt) } ?: current
                else -> current.minusMonths((months.coerceIn(1, 120) - 1).toLong())
            }

            val window = generateSequence(start) { month -> month.plusMonths(1) }
                .takeWhile { month -> !month.isAfter(current) }
                .toList()
                .takeLast(120)

            window.map { month ->
                val inMonth = transactions.filter { YearMonth.from(it.occurredAt) == month }
                MonthlyTrendPoint(
                    month = month,
                    expenseMinor = inMonth
                        .filter { it.type == TransactionType.EXPENSE }
                        .sumOf { it.amountMinor },
                    incomeMinor = inMonth
                        .filter { it.type == TransactionType.INCOME }
                        .sumOf { it.amountMinor },
                )
            }
        }
}
