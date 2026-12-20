package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.model.AccountBalance
import com.expensetracker.app.domain.model.AccountKind
import com.expensetracker.app.domain.model.TransactionType
import com.expensetracker.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveAccountBalancesUseCase(private val repository: TransactionRepository) {
    operator fun invoke(): Flow<List<AccountBalance>> = combine(
        repository.observeAllAccounts(),
        repository.observeTransactions(),
    ) { accounts, transactions ->
        val delta = mutableMapOf<Long, Long>()
        fun add(id: Long, amount: Long) {
            delta[id] = (delta[id] ?: 0L) + amount
        }
        transactions.forEach { tx ->
            when (tx.type) {
                TransactionType.EXPENSE -> add(tx.accountId, -tx.amountMinor)
                TransactionType.INCOME -> add(tx.accountId, tx.amountMinor)
                TransactionType.TRANSFER -> {
                    add(tx.accountId, -tx.amountMinor)
                    val to = tx.toAccountId
                    if (to != null) add(to, tx.amountMinor)
                }
            }
        }
        accounts
            .filter { !it.isArchived }
            .map { account -> AccountBalance(account = account, balanceMinor = delta[account.id] ?: 0L) }
            .sortedWith(
                compareBy(
                    { kindOrder(it.account.kind) },
                    { it.account.name.lowercase() },
                )
            )
    }
}

private fun kindOrder(kind: AccountKind): Int = when (kind) {
    AccountKind.CASH -> 0
    AccountKind.BANK -> 1
    AccountKind.CARD -> 2
    AccountKind.DIGITAL_WALLET -> 3
    AccountKind.SAVINGS -> 4
}
