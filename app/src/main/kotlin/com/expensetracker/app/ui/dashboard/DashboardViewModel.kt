package com.expensetracker.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.AccountBalance
import com.expensetracker.app.domain.model.AccountKind
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.model.MonthlySummary
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.repository.TransactionRepository
import com.expensetracker.app.domain.usecase.DeleteTransactionUseCase
import com.expensetracker.app.domain.usecase.GetMonthlySummaryUseCase
import com.expensetracker.app.domain.usecase.ObserveAccountBalancesUseCase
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
    val accountBalances: List<AccountBalance> = emptyList(),
    val amountsRevealed: Boolean = false,
    val isReady: Boolean = false,
) {
    val cashBalanceMinor: Long
        get() = accountBalances.filter { it.account.kind == AccountKind.CASH }.sumOf { it.balanceMinor }
    val bankBalanceMinor: Long
        get() = accountBalances.filter { it.account.kind == AccountKind.BANK }.sumOf { it.balanceMinor }
    val otherBalances: List<AccountBalance>
        get() = accountBalances.filter { it.account.kind != AccountKind.CASH && it.account.kind != AccountKind.BANK }
    val spendableBalanceMinor: Long
        get() = cashBalanceMinor + bankBalanceMinor

}

class DashboardViewModel(
    private val repository: TransactionRepository,
    private val observeMonthTransactions: ObserveMonthTransactionsUseCase,
    private val observeAccounts: ObserveAccountsUseCase,
    private val observeAllAccounts: ObserveAllAccountsUseCase,
    private val observeCategories: ObserveCategoriesUseCase,
    private val getMonthlySummary: GetMonthlySummaryUseCase,
    private val observeAccountBalances: ObserveAccountBalancesUseCase,
    private val deleteTransaction: DeleteTransactionUseCase,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val amountsRevealed = MutableStateFlow(false)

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
        observeAccountBalances(),
        amountsRevealed,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val month = values[0] as YearMonth
        @Suppress("UNCHECKED_CAST")
        val txs = values[1] as List<Transaction>
        @Suppress("UNCHECKED_CAST")
        val accounts = values[2] as List<Account>
        @Suppress("UNCHECKED_CAST")
        val categories = values[3] as List<Category>
        val summary = values[4] as MonthlySummary
        @Suppress("UNCHECKED_CAST")
        val balances = values[5] as List<AccountBalance>
        val revealed = values[6] as Boolean
        DashboardUiState(
            selectedMonth = month,
            transactions = txs,
            accounts = accounts,
            categories = categories,
            summary = summary,
            accountBalances = balances,
            amountsRevealed = revealed,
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

    fun toggleAmountsRevealed() {
        amountsRevealed.value = !amountsRevealed.value
    }

    companion object {
        fun factory(
            repository: TransactionRepository,
            observeMonthTransactions: ObserveMonthTransactionsUseCase,
            observeAccounts: ObserveAccountsUseCase,
            observeAllAccounts: ObserveAllAccountsUseCase,
            observeCategories: ObserveCategoriesUseCase,
            getMonthlySummary: GetMonthlySummaryUseCase,
            observeAccountBalances: ObserveAccountBalancesUseCase,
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
                    observeAccountBalances = observeAccountBalances,
                    deleteTransaction = deleteTransaction,
                ) as T
            }
        }
    }
}
