package com.expensetracker.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.model.MonthlySummary
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.repository.TransactionRepository
import com.expensetracker.app.domain.usecase.DeleteTransactionUseCase
import com.expensetracker.app.domain.usecase.GetMonthlySummaryUseCase
import com.expensetracker.app.domain.usecase.ObserveAccountsUseCase
import com.expensetracker.app.domain.usecase.ObserveAllAccountsUseCase
import com.expensetracker.app.domain.usecase.ObserveCategoriesUseCase
import com.expensetracker.app.domain.usecase.ObserveMonthTransactionsUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class DashboardUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val transactions: List<Transaction> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val summary: MonthlySummary = MonthlySummary(YearMonth.now(), 0, 0, 0, emptyList()),
    val isReady: Boolean = false,
)

class DashboardViewModel(
    private val repository: TransactionRepository,
    private val observeMonthTransactions: ObserveMonthTransactionsUseCase,
    private val observeAccounts: ObserveAccountsUseCase,
    private val observeAllAccounts: ObserveAllAccountsUseCase,
    private val observeCategories: ObserveCategoriesUseCase,
    private val getMonthlySummary: GetMonthlySummaryUseCase,
    private val deleteTransaction: DeleteTransactionUseCase,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthTransactions = selectedMonth.flatMapLatest { observeMonthTransactions(it) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthSummary = selectedMonth.flatMapLatest { getMonthlySummary(it) }

    val uiState: StateFlow<DashboardUiState> = combine(
        selectedMonth,
        monthTransactions,
        observeAllAccounts(),
        observeCategories(),
        monthSummary,
    ) { month, txs, accounts, categories, summary ->
        DashboardUiState(
            selectedMonth = month,
            transactions = txs,
            accounts = accounts,
            categories = categories,
            summary = summary,
            isReady = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    init {
        viewModelScope.launch { repository.ensureDefaults() }
    }

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonth.value = selectedMonth.value.plusMonths(1)
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch { deleteTransaction.invoke(id) }
    }

    companion object {
        fun factory(
            repository: TransactionRepository,
            observeMonthTransactions: ObserveMonthTransactionsUseCase,
            observeAccounts: ObserveAccountsUseCase,
            observeAllAccounts: ObserveAllAccountsUseCase,
            observeCategories: ObserveCategoriesUseCase,
            getMonthlySummary: GetMonthlySummaryUseCase,
            deleteTransaction: DeleteTransactionUseCase,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(
                    repository = repository,
                    observeMonthTransactions = observeMonthTransactions,
                    observeAccounts = observeAccounts,
                    observeAllAccounts = observeAllAccounts,
                    observeCategories = observeCategories,
                    getMonthlySummary = getMonthlySummary,
                    deleteTransaction = deleteTransaction,
                ) as T
            }
        }
    }
}
