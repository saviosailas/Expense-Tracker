package com.expensetracker.app.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.model.TransactionType
import com.expensetracker.app.domain.repository.TransactionRepository
import com.expensetracker.app.domain.usecase.ObserveAllAccountsUseCase
import com.expensetracker.app.domain.usecase.ObserveCategoriesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

data class DayActivity(
    val date: LocalDate,
    val transactions: List<Transaction>,
    val expenseMinor: Long,
    val incomeMinor: Long,
    val transferCount: Int,
) {
    val count: Int get() = transactions.size
    val netMinor: Long get() = incomeMinor - expenseMinor
}

data class ActivityUiState(
    val query: String = "",
    val typeFilter: TransactionType? = null,
    val selectedDate: LocalDate? = null,
    val transactions: List<Transaction> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
) {
    private val queryNorm: String get() = query.trim().lowercase()

    val filteredTransactions: List<Transaction>
        get() {
            val q = queryNorm
            return transactions.filter { tx ->
                val typeOk = typeFilter == null || tx.type == typeFilter
                val dateOk = selectedDate == null || tx.occurredAt.toLocalDate() == selectedDate
                val searchOk = if (q.isEmpty()) {
                    true
                } else {
                    val account = accounts.firstOrNull { it.id == tx.accountId }?.name.orEmpty()
                    val toAccount = tx.toAccountId?.let { id -> accounts.firstOrNull { it.id == id }?.name }.orEmpty()
                    val category = tx.categoryId?.let { id -> categories.firstOrNull { it.id == id }?.name }.orEmpty()
                    val amount = (tx.amountMinor / 100.0).toString()
                    val amountPlain = (tx.amountMinor / 100).toString()
                    val typeText = when (tx.type) {
                        TransactionType.EXPENSE -> "expense debit spent"
                        TransactionType.INCOME -> "income credit received"
                        TransactionType.TRANSFER -> "transfer atm move moved"
                    }
                    listOf(tx.note, account, toAccount, category, amount, amountPlain, typeText)
                        .any { it.lowercase().contains(q) }
                }
                typeOk && dateOk && searchOk
            }
        }

    val dayActivities: List<DayActivity>
        get() = filteredTransactions
            .groupBy { it.occurredAt.toLocalDate() }
            .map { (date, txs) ->
                DayActivity(
                    date = date,
                    transactions = txs.sortedByDescending { it.occurredAt },
                    expenseMinor = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor },
                    incomeMinor = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor },
                    transferCount = txs.count { it.type == TransactionType.TRANSFER },
                )
            }
            .sortedByDescending { it.date }

    val monthsWithActivity: List<YearMonth>
        get() = dayActivities.map { YearMonth.from(it.date) }.distinct()

    val totalExpenseMinor: Long get() = filteredTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
    val totalIncomeMinor: Long get() = filteredTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor }
}

class ActivityViewModel(
    repository: TransactionRepository,
    observeAllAccounts: ObserveAllAccountsUseCase,
    observeCategories: ObserveCategoriesUseCase,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val typeFilter = MutableStateFlow<TransactionType?>(null)
    private val selectedDate = MutableStateFlow<LocalDate?>(null)

    val uiState: StateFlow<ActivityUiState> = combine(
        query,
        typeFilter,
        selectedDate,
        repository.observeTransactions(),
        observeAllAccounts(),
        observeCategories(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        ActivityUiState(
            query = values[0] as String,
            typeFilter = values[1] as TransactionType?,
            selectedDate = values[2] as LocalDate?,
            transactions = values[3] as List<Transaction>,
            accounts = values[4] as List<Account>,
            categories = values[5] as List<Category>,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActivityUiState(),
    )

    fun onQueryChange(value: String) { query.value = value }
    fun onTypeFilterChange(value: TransactionType?) { typeFilter.value = value }
    fun onDateSelected(date: LocalDate?) {
        selectedDate.value = if (selectedDate.value == date) null else date
    }
    fun clearFilters() {
        query.value = ""
        typeFilter.value = null
        selectedDate.value = null
    }

    companion object {
        fun factory(
            repository: TransactionRepository,
            observeAllAccounts: ObserveAllAccountsUseCase,
            observeCategories: ObserveCategoriesUseCase,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ActivityViewModel(repository, observeAllAccounts, observeCategories) as T
            }
        }
    }
}
