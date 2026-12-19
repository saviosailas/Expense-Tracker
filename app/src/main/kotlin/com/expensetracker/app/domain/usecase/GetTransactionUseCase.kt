package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.repository.TransactionRepository

class GetTransactionUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(id: Long): Transaction? = repository.getTransaction(id)
}
