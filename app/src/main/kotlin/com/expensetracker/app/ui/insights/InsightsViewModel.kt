package com.expensetracker.app.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.model.MonthlyTrendPoint
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.model.TransactionType
import com.expensetracker.app.domain.repository.TransactionRepository
import com.expensetracker.app.domain.usecase.ObserveCategoriesUseCase
import com.expensetracker.app.domain.usecase.ObserveMonthlyTrendsUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

data class CategoryShare(
    val name: String,
    val totalMinor: Long,
    val count: Int,
    val percent: Int,
)

data class InsightsUiState(
    val rangeMonths: Int? = 6,
    val selectedMonth: YearMonth = YearMonth.now(),
    val trend: List<MonthlyTrendPoint> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val categories: List<Category> = emptyList(),
) {
    val selectedPoint: MonthlyTrendPoint?
        get() = trend.firstOrNull { it.month == selectedMonth } ?: trend.lastOrNull()

    val totalExpenseMinor: Long
        get() = trend.sumOf { it.expenseMinor }

    val totalIncomeMinor: Long
        get() = trend.sumOf { it.incomeMinor }

    val netMinor: Long
        get() = totalIncomeMinor - totalExpenseMinor

    val averageExpenseMinor: Long
        get() = if (trend.isEmpty()) 0L else totalExpenseMinor / trend.size

    val savingsRatePercent: Int?
        get() = if (totalIncomeMinor <= 0L) {
            null
        } else {
            ((netMinor * 100) / totalIncomeMinor).toInt().coerceIn(-100, 100)
        }

    val selectedTransactions: List<Transaction>
        get() = transactions.filter { YearMonth.from(it.occurredAt) == selectedMonth }

    val largestExpense: Transaction?
        get() = selectedTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .maxByOrNull { it.amountMinor }

    val spendingDays: Int
        get() = selectedTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .map { it.occurredAt.toLocalDate() }
            .distinct()
            .size

    val averageSpendPerDay: Long
        get() = if (spendingDays == 0) 0L else selectedPoint?.expenseMinor?.div(spendingDays) ?: 0L

    fun categoryShares(type: TransactionType): List<CategoryShare> {
        val inType = selectedTransactions.filter { it.type == type }
        val total = inType.sumOf { it.amountMinor }.coerceAtLeast(1L)
        return inType
            .groupBy { it.categoryId }
            .map { (categoryId, items) ->
                val amount = items.sumOf { it.amountMinor }
                CategoryShare(
                    name = categoryId?.let { id -> categories.firstOrNull { it.id == id }?.name } ?: "Uncategorized",
                    totalMinor = amount,
                    count = items.size,
                    percent = ((amount * 100) / total).toInt().coerceIn(0, 100),
                )
            }
            .sortedByDescending { it.totalMinor }
    }
}

class InsightsViewModel(
    private val repository: TransactionRepository,
    private val observeCategories: ObserveCategoriesUseCase,
    private val observeMonthlyTrends: ObserveMonthlyTrendsUseCase,
) : ViewModel() {

    private val rangeMonths = MutableStateFlow<Int?>(6)
    private val requestedMonth = MutableStateFlow(YearMonth.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val trend = rangeMonths.flatMapLatest { months -> observeMonthlyTrends(months) }

    val uiState: StateFlow<InsightsUiState> = combine(
        rangeMonths,
        requestedMonth,
        trend,
        repository.observeTransactions(),
        observeCategories(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val months = values[0] as Int?
        val requested = values[1] as YearMonth
        @Suppress("UNCHECKED_CAST")
        val points = values[2] as List<MonthlyTrendPoint>
        @Suppress("UNCHECKED_CAST")
        val transactions = values[3] as List<Transaction>
        @Suppress("UNCHECKED_CAST")
        val categories = values[4] as List<Category>

        val availableMonths = points.map { it.month }
        val selected = if (requested in availableMonths) requested else (availableMonths.lastOrNull() ?: YearMonth.now())

        InsightsUiState(
            rangeMonths = months,
            selectedMonth = selected,
            trend = points,
            transactions = transactions,
            categories = categories,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState(),
    )

    fun setRange(months: Int?) {
        rangeMonths.value = months
    }

    fun selectMonth(month: YearMonth) {
        requestedMonth.value = month
    }

    companion object {
        fun factory(
            repository: TransactionRepository,
            observeCategories: ObserveCategoriesUseCase,
            observeMonthlyTrends: ObserveMonthlyTrendsUseCase,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return InsightsViewModel(
                    repository = repository,
                    observeCategories = observeCategories,
                    observeMonthlyTrends = observeMonthlyTrends,
                ) as T
            }
        }
    }
}
