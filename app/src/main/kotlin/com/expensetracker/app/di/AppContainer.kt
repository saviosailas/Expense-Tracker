package com.expensetracker.app.di

import android.content.Context
import androidx.room.Room
import com.expensetracker.app.data.backup.ZipBackupRepository
import com.expensetracker.app.data.local.AppDatabase
import com.expensetracker.app.data.repository.RoomTransactionRepository
import com.expensetracker.app.domain.repository.BackupRepository
import com.expensetracker.app.domain.repository.TransactionRepository
import com.expensetracker.app.domain.usecase.AddAccountUseCase
import com.expensetracker.app.domain.usecase.AddCategoryUseCase
import com.expensetracker.app.domain.usecase.AddTransactionUseCase
import com.expensetracker.app.domain.usecase.ArchiveAccountUseCase
import com.expensetracker.app.domain.usecase.DeleteCategoryUseCase
import com.expensetracker.app.domain.usecase.DeleteTransactionUseCase
import com.expensetracker.app.domain.usecase.ExportBackupUseCase
import com.expensetracker.app.domain.usecase.ImportBackupUseCase
import com.expensetracker.app.domain.usecase.GetMonthlySummaryUseCase
import com.expensetracker.app.domain.usecase.GetTransactionUseCase
import com.expensetracker.app.domain.usecase.ObserveAccountBalancesUseCase
import com.expensetracker.app.domain.usecase.ObserveAccountsUseCase
import com.expensetracker.app.domain.usecase.ObserveAllAccountsUseCase
import com.expensetracker.app.domain.usecase.ObserveCategoriesUseCase
import com.expensetracker.app.domain.usecase.ObserveMonthTransactionsUseCase
import com.expensetracker.app.domain.usecase.ObserveMonthlyTrendsUseCase
import com.expensetracker.app.domain.usecase.UpdateAccountUseCase
import com.expensetracker.app.domain.usecase.UpdateCategoryUseCase
import com.expensetracker.app.domain.usecase.UpdateTransactionUseCase

/**
 * Minimal manual DI container. No Hilt/Dagger to keep the project lightweight and privacy-focused.
 * The container is owned by the Application and exposed as a singleton.
 */
class AppContainer(context: Context) {
    private val db: AppDatabase = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "expense-tracker.db",
    ).fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    val repository: TransactionRepository = RoomTransactionRepository(
        db = db,
        transactionDao = db.transactionDao(),
        accountDao = db.accountDao(),
        categoryDao = db.categoryDao(),
    )

    val backupRepository: BackupRepository = ZipBackupRepository(
        context = context.applicationContext,
        db = db,
        transactionDao = db.transactionDao(),
        accountDao = db.accountDao(),
        categoryDao = db.categoryDao(),
    )

    val observeMonthTransactions = ObserveMonthTransactionsUseCase(repository)
    val observeMonthlyTrends = ObserveMonthlyTrendsUseCase(repository)
    val observeAccounts = ObserveAccountsUseCase(repository)
    val observeAllAccounts = ObserveAllAccountsUseCase(repository)
    val observeCategories = ObserveCategoriesUseCase(repository)
    val getMonthlySummary = GetMonthlySummaryUseCase(repository)
    val observeAccountBalances = ObserveAccountBalancesUseCase(repository)
    val addTransaction = AddTransactionUseCase(repository)
    val updateTransaction = UpdateTransactionUseCase(repository)
    val deleteTransaction = DeleteTransactionUseCase(repository)
    val getTransaction = GetTransactionUseCase(repository)

    val addCategory = AddCategoryUseCase(repository)
    val updateCategory = UpdateCategoryUseCase(repository)
    val deleteCategory = DeleteCategoryUseCase(repository)

    val addAccount = AddAccountUseCase(repository)
    val updateAccount = UpdateAccountUseCase(repository)
    val archiveAccount = ArchiveAccountUseCase(repository)

    val exportBackup = ExportBackupUseCase(backupRepository)
    val importBackup = ImportBackupUseCase(backupRepository)
}
