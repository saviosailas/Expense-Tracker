package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow

class ObserveAllAccountsUseCase(private val repository: TransactionRepository) {
    operator fun invoke(): Flow<List<Account>> = repository.observeAllAccounts()
}
