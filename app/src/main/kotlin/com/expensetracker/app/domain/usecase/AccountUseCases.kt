package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.AccountKind
import com.expensetracker.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.first

sealed class AccountResult {
    data class Success(val id: Long) : AccountResult()
    data class Error(val message: String) : AccountResult()
}

class AddAccountUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(name: String, kind: AccountKind): AccountResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return AccountResult.Error("Account name can't be empty")
        if (trimmed.length < 2) return AccountResult.Error("Account name is too short")
        if (repository.observeAllAccounts().first().any { it.name.equals(trimmed, ignoreCase = true) }) {
            return AccountResult.Error("Account already exists")
        }
        val id = repository.upsertAccount(Account(name = trimmed, kind = kind))
        return AccountResult.Success(id)
    }
}

class UpdateAccountUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(account: Account, newName: String, kind: AccountKind): AccountResult {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return AccountResult.Error("Account name can't be empty")
        if (trimmed.length < 2) return AccountResult.Error("Account name is too short")
        if (repository.observeAllAccounts().first().any {
                it.id != account.id && it.name.equals(trimmed, ignoreCase = true)
            }) {
            return AccountResult.Error("Account already exists")
        }
        val id = repository.upsertAccount(account.copy(name = trimmed, kind = kind))
        return AccountResult.Success(id)
    }
}

class ArchiveAccountUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(account: Account): AccountResult {
        val id = repository.upsertAccount(account.copy(isArchived = true))
        return AccountResult.Success(id)
    }
}
