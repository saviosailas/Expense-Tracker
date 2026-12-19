package com.expensetracker.app.domain.repository

import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.model.Transaction
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

interface TransactionRepository {
    fun observeTransactions(): Flow<List<Transaction>>
    fun observeTransactionsForMonth(month: YearMonth): Flow<List<Transaction>>
    fun observeAccounts(): Flow<List<Account>>
    fun observeCategories(): Flow<List<Category>>

    suspend fun getTransaction(id: Long): Transaction?
    suspend fun upsertTransaction(transaction: Transaction): Long
    suspend fun deleteTransaction(id: Long)

    suspend fun upsertAccount(account: Account): Long
    suspend fun deleteAccount(id: Long)

    suspend fun ensureDefaults()
}
