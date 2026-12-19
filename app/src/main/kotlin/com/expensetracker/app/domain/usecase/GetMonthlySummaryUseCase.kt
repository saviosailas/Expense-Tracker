package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.model.CategoryTotal
import com.expensetracker.app.domain.model.MonthlySummary
import com.expensetracker.app.domain.model.TransactionType
import com.expensetracker.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.YearMonth

class GetMonthlySummaryUseCase(private val repository: TransactionRepository) {
    operator fun invoke(month: YearMonth): Flow<MonthlySummary> {
        return combine(
            repository.observeTransactionsForMonth(month),
            repository.observeCategories(),
        ) { transactions, categories ->
            val categoryById = categories.associateBy { it.id }
            val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
            val income = transactions.filter { it.type == TransactionType.INCOME }

            val totalExpense = expenses.sumOf { it.amountMinor }
            val totalIncome = income.sumOf { it.amountMinor }

            val byCategory = expenses
                .groupBy { it.categoryId }
                .map { (catId, txs) ->
                    CategoryTotal(
                        category = catId?.let { categoryById[it] },
                        totalMinor = txs.sumOf { it.amountMinor },
                    )
                }
                .sortedByDescending { it.totalMinor }

            MonthlySummary(
                month = month,
                totalExpenseMinor = totalExpense,
                totalIncomeMinor = totalIncome,
                netMinor = totalIncome - totalExpense,
                byCategory = byCategory,
            )
        }
    }
}
