package com.expensetracker.app.data.repository

import com.expensetracker.app.data.local.AccountDao
import com.expensetracker.app.data.local.AppDatabase
import com.expensetracker.app.data.local.CategoryDao
import com.expensetracker.app.data.local.TransactionDao
import com.expensetracker.app.data.local.toDomain
import com.expensetracker.app.data.local.toEntity
import com.expensetracker.app.data.local.toEpochMillis
import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.AccountKind
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class RoomTransactionRepository(
    private val db: AppDatabase,
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
) : TransactionRepository {

    override fun observeTransactions(): Flow<List<Transaction>> =
        transactionDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeTransactionsForMonth(month: YearMonth): Flow<List<Transaction>> {
        val zone = ZoneId.systemDefault()
        val start = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return transactionDao.observeForRange(start, end).map { list -> list.map { it.toDomain() } }
    }

    override fun observeAccounts(): Flow<List<Account>> =
        accountDao.observeActive().map { list -> list.map { it.toDomain() } }

    override fun observeAllAccounts(): Flow<List<Account>> =
        accountDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getTransaction(id: Long): Transaction? =
        transactionDao.getById(id)?.toDomain()

    override suspend fun countTransactionsWithCategory(categoryId: Long): Int =
        transactionDao.countByCategory(categoryId)

    override suspend fun upsertTransaction(transaction: Transaction): Long {
        val entity = transaction.toEntity()
        return if (transaction.id == 0L) {
            transactionDao.insert(entity)
        } else {
            transactionDao.update(entity)
            transaction.id
        }
    }

    override suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteById(id)
    }

    override suspend fun upsertAccount(account: Account): Long {
        val entity = account.toEntity()
        return if (account.id == 0L) accountDao.insert(entity) else {
            accountDao.update(entity)
            account.id
        }
    }

    override suspend fun archiveAccount(id: Long) {
        accountDao.archiveById(id)
    }

    override suspend fun upsertCategory(category: Category): Long {
        val entity = category.toEntity()
        return if (category.id == 0L) categoryDao.insert(entity) else {
            categoryDao.update(entity)
            category.id
        }
    }

    override suspend fun deleteCategory(id: Long) {
        categoryDao.deleteById(id)
    }

    override suspend fun ensureDefaults() {
        // Simple idempotent seeding on fresh DB.
        if (accountDao.count() == 0) {
            val defaults = listOf(
                com.expensetracker.app.data.local.AccountEntity(name = "Cash", kind = AccountKind.CASH.name),
                com.expensetracker.app.data.local.AccountEntity(name = "Bank account", kind = AccountKind.BANK.name),
                com.expensetracker.app.data.local.AccountEntity(name = "Credit card", kind = AccountKind.CARD.name),
            )
            defaults.forEach { accountDao.insert(it) }
        }
        if (categoryDao.count() == 0) {
            val defaults = listOf(
                com.expensetracker.app.data.local.CategoryEntity(name = "Food", iconKey = "food", isDefault = true),
                com.expensetracker.app.data.local.CategoryEntity(name = "Transport", iconKey = "transport", isDefault = true),
                com.expensetracker.app.data.local.CategoryEntity(name = "Groceries", iconKey = "groceries", isDefault = true),
                com.expensetracker.app.data.local.CategoryEntity(name = "Bills", iconKey = "bills", isDefault = true),
                com.expensetracker.app.data.local.CategoryEntity(name = "Shopping", iconKey = "shopping", isDefault = true),
                com.expensetracker.app.data.local.CategoryEntity(name = "Health", iconKey = "health", isDefault = true),
                com.expensetracker.app.data.local.CategoryEntity(name = "Entertainment", iconKey = "entertainment", isDefault = true),
                com.expensetracker.app.data.local.CategoryEntity(name = "Other", iconKey = "other", isDefault = true),
            )
            categoryDao.insertAll(defaults)
        }
    }
}
