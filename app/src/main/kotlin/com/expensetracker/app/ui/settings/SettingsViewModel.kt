package com.expensetracker.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.AccountKind
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.repository.TransactionRepository
import com.expensetracker.app.domain.usecase.AccountResult
import com.expensetracker.app.domain.usecase.AddAccountUseCase
import com.expensetracker.app.domain.usecase.AddCategoryUseCase
import com.expensetracker.app.domain.usecase.ArchiveAccountUseCase
import com.expensetracker.app.domain.usecase.CategoryResult
import com.expensetracker.app.domain.usecase.DeleteCategoryUseCase
import com.expensetracker.app.domain.usecase.ObserveAllAccountsUseCase
import com.expensetracker.app.domain.usecase.ObserveCategoriesUseCase
import com.expensetracker.app.domain.usecase.UpdateAccountUseCase
import com.expensetracker.app.domain.usecase.UpdateCategoryUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val message: String? = null,
)

class SettingsViewModel(
    private val repository: TransactionRepository,
    observeAllAccounts: ObserveAllAccountsUseCase,
    observeCategories: ObserveCategoriesUseCase,
    private val addCategory: AddCategoryUseCase,
    private val updateCategory: UpdateCategoryUseCase,
    private val deleteCategory: DeleteCategoryUseCase,
    private val addAccount: AddAccountUseCase,
    private val updateAccount: UpdateAccountUseCase,
    private val archiveAccount: ArchiveAccountUseCase,
) : ViewModel() {

    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        observeAllAccounts(),
        observeCategories(),
        message,
    ) { accounts, categories, msg ->
        SettingsUiState(accounts = accounts, categories = categories, message = msg)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    init {
        viewModelScope.launch { repository.ensureDefaults() }
    }

    fun clearMessage() { message.value = null }

    fun addCategory(name: String) = viewModelScope.launch {
        message.value = when (val r = addCategory.invoke(name)) {
            is CategoryResult.Success -> "Category added"
            is CategoryResult.Error -> r.message
        }
    }

    fun renameCategory(category: Category, newName: String) = viewModelScope.launch {
        message.value = when (val r = updateCategory.invoke(category, newName)) {
            is CategoryResult.Success -> "Category updated"
            is CategoryResult.Error -> r.message
        }
    }

    fun deleteCategory(category: Category) = viewModelScope.launch {
        message.value = when (val r = deleteCategory.invoke(category)) {
            is CategoryResult.Success -> "Category deleted"
            is CategoryResult.Error -> r.message
        }
    }

    fun addAccount(name: String, kind: AccountKind) = viewModelScope.launch {
        message.value = when (val r = addAccount.invoke(name, kind)) {
            is AccountResult.Success -> "Account added"
            is AccountResult.Error -> r.message
        }
    }

    fun updateAccount(account: Account, name: String, kind: AccountKind) = viewModelScope.launch {
        message.value = when (val r = updateAccount.invoke(account, name, kind)) {
            is AccountResult.Success -> "Account updated"
            is AccountResult.Error -> r.message
        }
    }

    fun archiveAccount(account: Account) = viewModelScope.launch {
        message.value = when (val r = archiveAccount.invoke(account)) {
            is AccountResult.Success -> "Account archived"
            is AccountResult.Error -> r.message
        }
    }

    companion object {
        fun factory(
            repository: TransactionRepository,
            observeAllAccounts: ObserveAllAccountsUseCase,
            observeCategories: ObserveCategoriesUseCase,
            addCategory: AddCategoryUseCase,
            updateCategory: UpdateCategoryUseCase,
            deleteCategory: DeleteCategoryUseCase,
            addAccount: AddAccountUseCase,
            updateAccount: UpdateAccountUseCase,
            archiveAccount: ArchiveAccountUseCase,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    repository = repository,
                    observeAllAccounts = observeAllAccounts,
                    observeCategories = observeCategories,
                    addCategory = addCategory,
                    updateCategory = updateCategory,
                    deleteCategory = deleteCategory,
                    addAccount = addAccount,
                    updateAccount = updateAccount,
                    archiveAccount = archiveAccount,
                ) as T
            }
        }
    }
}
