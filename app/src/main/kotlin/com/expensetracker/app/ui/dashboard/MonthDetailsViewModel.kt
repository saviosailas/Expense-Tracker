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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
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
) : ViewModel() {

    private val currentMonth = YearMonth.now()

    val uiState: StateFlow<MonthDetailsUiState> = combine(
        getMonthlySummary(currentMonth),
        observeAccountBalances(),
        observeMonthTransactions(currentMonth),
        observeAllAccounts(),
        observeCategories(),
    ) { summary, balances, txs, accounts, categories ->
        MonthDetailsUiState(
            selectedMonth = currentMonth,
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

    companion object {
        fun factory(
            observeMonthTransactions: ObserveMonthTransactionsUseCase,
            observeAllAccounts: ObserveAllAccountsUseCase,
            observeCategories: ObserveCategoriesUseCase,
            getMonthlySummary: GetMonthlySummaryUseCase,
            observeAccountBalances: ObserveAccountBalancesUseCase,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MonthDetailsViewModel(
                    observeMonthTransactions = observeMonthTransactions,
                    observeAllAccounts = observeAllAccounts,
                    observeCategories = observeCategories,
                    getMonthlySummary = getMonthlySummary,
                    observeAccountBalances = observeAccountBalances,
                ) as T
            }
        }
    }
}
