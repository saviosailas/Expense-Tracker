package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.repository.TransactionRepository

class DeleteTransactionUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteTransaction(id)
}
