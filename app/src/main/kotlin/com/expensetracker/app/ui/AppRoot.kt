package com.expensetracker.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.expensetracker.app.di.AppContainer
import com.expensetracker.app.ui.backup.BackupScreen
import com.expensetracker.app.ui.backup.BackupViewModel
import com.expensetracker.app.ui.add.AddEditTransactionScreen
import com.expensetracker.app.ui.add.AddEditTransactionViewModel
import com.expensetracker.app.ui.dashboard.DashboardScreen
import com.expensetracker.app.ui.dashboard.DashboardViewModel
import com.expensetracker.app.ui.navigation.AddEditTransactionRoute
import com.expensetracker.app.ui.navigation.BackupRoute
import com.expensetracker.app.ui.navigation.ActivityRoute
import com.expensetracker.app.ui.navigation.DashboardRoute
import com.expensetracker.app.ui.navigation.InsightsRoute
import com.expensetracker.app.ui.navigation.MonthDetailsRoute
import com.expensetracker.app.ui.navigation.SettingsRoute
import com.expensetracker.app.ui.dashboard.MonthDetailsScreen
import com.expensetracker.app.ui.dashboard.MonthDetailsViewModel
import com.expensetracker.app.ui.insights.InsightsScreen
import com.expensetracker.app.ui.insights.InsightsViewModel
import com.expensetracker.app.ui.settings.SettingsScreen
import com.expensetracker.app.ui.settings.SettingsViewModel
import com.expensetracker.app.ui.activity.ActivityScreen
import com.expensetracker.app.ui.activity.ActivityViewModel

@Composable
fun AppRoot(container: AppContainer, modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(DashboardRoute)

    NavDisplay(
        modifier = modifier,
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<DashboardRoute> {
                val vm: DashboardViewModel = viewModel(
                    factory = DashboardViewModel.factory(
                        repository = container.repository,
                        observeMonthTransactions = container.observeMonthTransactions,
                        observeAccounts = container.observeAccounts,
                        observeAllAccounts = container.observeAllAccounts,
                        observeCategories = container.observeCategories,
                        getMonthlySummary = container.getMonthlySummary,
                        observeAccountBalances = container.observeAccountBalances,
                        deleteTransaction = container.deleteTransaction,
                    )
                )
                val state by vm.uiState.collectAsStateWithLifecycle()
                DashboardScreen(
                    state = state,
                    onAdd = { backStack.add(AddEditTransactionRoute(null)) },
                    onOpenSettings = { backStack.add(SettingsRoute) },
                    onOpenDetails = { backStack.add(MonthDetailsRoute) },
                    onOpenInsights = { backStack.add(InsightsRoute) },
                    onOpenActivity = { backStack.add(ActivityRoute) },
                    onToggleReveal = vm::toggleAmountsRevealed,
                )
            }
            entry<MonthDetailsRoute> {
                val vm: MonthDetailsViewModel = viewModel(
                    factory = MonthDetailsViewModel.factory(
                        observeMonthTransactions = container.observeMonthTransactions,
                        observeAllAccounts = container.observeAllAccounts,
                        observeCategories = container.observeCategories,
                        getMonthlySummary = container.getMonthlySummary,
                        observeAccountBalances = container.observeAccountBalances,
                        deleteTransaction = container.deleteTransaction,
                    )
                )
                val state by vm.uiState.collectAsStateWithLifecycle()
                MonthDetailsScreen(
                    state = state,
                    onBack = { backStack.removeLastOrNull() },
                    onPrevMonth = vm::previousMonth,
                    onNextMonth = vm::nextMonth,
                    onSelectMonth = vm::selectMonth,
                    onEditTransaction = { id -> backStack.add(AddEditTransactionRoute(id)) },
                )
            }
            entry<InsightsRoute> {
                val vm: InsightsViewModel = viewModel(
                    factory = InsightsViewModel.factory(
                        repository = container.repository,
                        observeCategories = container.observeCategories,
                        observeMonthlyTrends = container.observeMonthlyTrends,
                    )
                )
                val state by vm.uiState.collectAsStateWithLifecycle()
                InsightsScreen(
                    state = state,
                    onBack = { backStack.removeLastOrNull() },
                    onRangeChange = vm::setRange,
                    onSelectMonth = vm::selectMonth,
                )
            }
            entry<ActivityRoute> {
                val vm: ActivityViewModel = viewModel(
                    factory = ActivityViewModel.factory(
                        repository = container.repository,
                        observeAllAccounts = container.observeAllAccounts,
                        observeCategories = container.observeCategories,
                    )
                )
                val state by vm.uiState.collectAsStateWithLifecycle()
                ActivityScreen(
                    state = state,
                    onBack = { backStack.removeLastOrNull() },
                    onQueryChange = vm::onQueryChange,
                    onTypeFilterChange = vm::onTypeFilterChange,
                    onDateSelected = vm::onDateSelected,
                    onEditTransaction = { id -> backStack.add(AddEditTransactionRoute(id)) },
                    onClearFilters = vm::clearFilters,
                )
            }
            entry<SettingsRoute> {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(
                        repository = container.repository,
                        observeAllAccounts = container.observeAllAccounts,
                        observeCategories = container.observeCategories,
                        addCategory = container.addCategory,
                        updateCategory = container.updateCategory,
                        deleteCategory = container.deleteCategory,
                        addAccount = container.addAccount,
                        updateAccount = container.updateAccount,
                        archiveAccount = container.archiveAccount,
                    )
                )
                val state by vm.uiState.collectAsStateWithLifecycle()
                SettingsScreen(
                    state = state,
                    onBack = { backStack.removeLastOrNull() },
                    onAddCategory = vm::addCategory,
                    onRenameCategory = vm::renameCategory,
                    onDeleteCategory = vm::deleteCategory,
                    onAddAccount = vm::addAccount,
                    onUpdateAccount = vm::updateAccount,
                    onArchiveAccount = vm::archiveAccount,
                    onMessageShown = vm::clearMessage,
                    onOpenBackup = { backStack.add(BackupRoute) },
                )
            }
            entry<BackupRoute> {
                val vm: BackupViewModel = viewModel(
                    factory = BackupViewModel.factory(
                        repository = container.backupRepository,
                        exportBackup = container.exportBackup,
                        importBackup = container.importBackup,
                    )
                )
                BackupScreen(
                    viewModel = vm,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<AddEditTransactionRoute> { route ->
                val vm: AddEditTransactionViewModel = viewModel(
                    factory = AddEditTransactionViewModel.factory(
                        transactionId = route.transactionId,
                        repository = container.repository,
                        observeAccounts = container.observeAllAccounts,
                        observeCategories = container.observeCategories,
                        addTransaction = container.addTransaction,
                        updateTransaction = container.updateTransaction,
                        getTransaction = container.getTransaction,
                        deleteTransaction = container.deleteTransaction,
                    )
                )
                val state by vm.uiState.collectAsStateWithLifecycle()
                AddEditTransactionScreen(
                    state = state,
                    onBack = { backStack.removeLastOrNull() },
                    onAmountChange = vm::onAmountChange,
                    onTypeChange = vm::onTypeChange,
                    onAccountChange = vm::onAccountChange,
                    onToAccountChange = vm::onToAccountChange,
                    onCategoryChange = vm::onCategoryChange,
                    onNoteChange = vm::onNoteChange,
                    onDateChange = vm::onDateChange,
                    onTimeChange = vm::onTimeChange,
                    onSave = vm::save,
                    onDelete = vm::delete,
                )
            }
        }
    )
}
