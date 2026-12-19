package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

class ObserveMonthTransactionsUseCase(private val repository: TransactionRepository) {
    operator fun invoke(month: YearMonth): Flow<List<Transaction>> =
        repository.observeTransactionsForMonth(month)
}
