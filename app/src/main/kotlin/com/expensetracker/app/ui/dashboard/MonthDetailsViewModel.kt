package com.expensetracker.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.AccountBalance
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.model.MonthlySummary
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.usecase.GetMonthlySummaryUseCase
import com.expensetracker.app.domain.usecase.ObserveAccountBalancesUseCase
import com.expensetracker.app.domain.usecase.ObserveAllAccountsUseCase
import com.expensetracker.app.domain.usecase.ObserveCategoriesUseCase
import com.expensetracker.app.domain.usecase.ObserveMonthTransactionsUseCase
import com.expensetracker.app.domain.usecase.DeleteTransactionUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class MonthDetailsUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val summary: MonthlySummary = MonthlySummary(YearMonth.now(), 0, 0, 0, emptyList()),
    val accountBalances: List<AccountBalance> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
) {
    val cashBalanceMinor: Long
        get() = accountBalances.filter { it.account.kind == com.expensetracker.app.domain.model.AccountKind.CASH }.sumOf { it.balanceMinor }
    val bankBalanceMinor: Long
        get() = accountBalances.filter { it.account.kind == com.expensetracker.app.domain.model.AccountKind.BANK }.sumOf { it.balanceMinor }
    val otherBalances: List<AccountBalance>
        get() = accountBalances.filter {
            it.account.kind != com.expensetracker.app.domain.model.AccountKind.CASH &&
                it.account.kind != com.expensetracker.app.domain.model.AccountKind.BANK
        }
}

class MonthDetailsViewModel(
    observeMonthTransactions: ObserveMonthTransactionsUseCase,
    observeAllAccounts: ObserveAllAccountsUseCase,
    observeCategories: ObserveCategoriesUseCase,
    getMonthlySummary: GetMonthlySummaryUseCase,
    observeAccountBalances: ObserveAccountBalancesUseCase,
    private val deleteTransaction: DeleteTransactionUseCase,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthTransactions = selectedMonth.flatMapLatest { observeMonthTransactions(it) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthSummary = selectedMonth.flatMapLatest { getMonthlySummary(it) }

    val uiState: StateFlow<MonthDetailsUiState> = combine(
        selectedMonth,
        monthSummary,
        observeAccountBalances(),
        monthTransactions,
        observeAllAccounts(),
        observeCategories(),
    ) { values ->
        val month = values[0] as YearMonth
        val summary = values[1] as MonthlySummary
        @Suppress("UNCHECKED_CAST")
        val balances = values[2] as List<AccountBalance>
        @Suppress("UNCHECKED_CAST")
        val txs = values[3] as List<Transaction>
        @Suppress("UNCHECKED_CAST")
        val accounts = values[4] as List<Account>
        @Suppress("UNCHECKED_CAST")
        val categories = values[5] as List<Category>
        MonthDetailsUiState(
            selectedMonth = month,
            summary = summary,
            accountBalances = balances,
            transactions = txs,
            accounts = accounts,
            categories = categories,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MonthDetailsUiState(),
    )

    fun previousMonth() { selectedMonth.value = selectedMonth.value.minusMonths(1) }
    fun nextMonth() { selectedMonth.value = selectedMonth.value.plusMonths(1) }
    fun selectMonth(month: YearMonth) { selectedMonth.value = month }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch { deleteTransaction.invoke(id) }
    }

    companion object {
        fun factory(
            observeMonthTransactions: ObserveMonthTransactionsUseCase,
            observeAllAccounts: ObserveAllAccountsUseCase,
            observeCategories: ObserveCategoriesUseCase,
            getMonthlySummary: GetMonthlySummaryUseCase,
            observeAccountBalances: ObserveAccountBalancesUseCase,
            deleteTransaction: DeleteTransactionUseCase,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MonthDetailsViewModel(
                    observeMonthTransactions = observeMonthTransactions,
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
