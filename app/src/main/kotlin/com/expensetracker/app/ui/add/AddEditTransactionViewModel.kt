package com.expensetracker.app.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.model.Money
import com.expensetracker.app.domain.model.TransactionDraft
import com.expensetracker.app.domain.model.TransactionType
import com.expensetracker.app.domain.repository.TransactionRepository
import com.expensetracker.app.domain.usecase.AddTransactionUseCase
import com.expensetracker.app.domain.usecase.DeleteTransactionUseCase
import com.expensetracker.app.domain.usecase.GetTransactionUseCase
import com.expensetracker.app.domain.usecase.ObserveAllAccountsUseCase
import com.expensetracker.app.domain.usecase.ObserveCategoriesUseCase
import com.expensetracker.app.domain.usecase.SaveTransactionResult
import com.expensetracker.app.domain.usecase.UpdateTransactionUseCase
import com.expensetracker.app.domain.usecase.inferTransferHint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class AddEditUiState(
    val draft: TransactionDraft = TransactionDraft(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
    val deleted: Boolean = false,
    val inferredTransferHint: String? = null,
)

class AddEditTransactionViewModel(
    private val transactionId: Long?,
    private val repository: TransactionRepository,
    private val observeAccounts: ObserveAllAccountsUseCase,
    private val observeCategories: ObserveCategoriesUseCase,
    private val addTransaction: AddTransactionUseCase,
    private val updateTransaction: UpdateTransactionUseCase,
    private val getTransaction: GetTransactionUseCase,
    private val deleteTransaction: DeleteTransactionUseCase,
) : ViewModel() {

    private val draft = MutableStateFlow(TransactionDraft())
    private val saving = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val saved = MutableStateFlow(false)
    private val deleted = MutableStateFlow(false)

    val uiState: StateFlow<AddEditUiState> = combine(
        draft,
        observeAccounts(),
        observeCategories(),
        saving,
        error,
        saved,
        deleted,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val d = values[0] as TransactionDraft
        @Suppress("UNCHECKED_CAST")
        val accounts = values[1] as List<Account>
        @Suppress("UNCHECKED_CAST")
        val categories = values[2] as List<Category>
        val isSaving = values[3] as Boolean
        val err = values[4] as String?
        val isSaved = values[5] as Boolean
        val isDeleted = values[6] as Boolean

        // Default account selection once accounts load (display + save must agree).
        val resolvedDraft = if (d.accountId == null) {
            accounts.firstOrNull { !it.isArchived }?.let { d.copy(accountId = it.id) } ?: d
        } else d

        val from = accounts.firstOrNull { it.id == resolvedDraft.accountId }
        val to = accounts.firstOrNull { it.id == resolvedDraft.toAccountId }
        val hint = if (resolvedDraft.type != TransactionType.TRANSFER) inferTransferHint(from, to) else null

        AddEditUiState(
            draft = resolvedDraft,
            accounts = accounts,
            categories = categories,
            isEditing = transactionId != null,
            isSaving = isSaving,
            error = err,
            saved = isSaved,
            deleted = isDeleted,
            inferredTransferHint = hint,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AddEditUiState(isEditing = transactionId != null),
    )

    init {
        viewModelScope.launch { repository.ensureDefaults() }
        if (transactionId != null) {
            viewModelScope.launch {
                val tx = getTransaction(transactionId) ?: return@launch
                draft.value = TransactionDraft(
                    type = tx.type,
                    amountInput = (tx.amountMinor / 100.0).toString().removeSuffix(".0"),
                    accountId = tx.accountId,
                    toAccountId = tx.toAccountId,
                    categoryId = tx.categoryId,
                    note = tx.note,
                    occurredAt = tx.occurredAt,
                )
            }
        } else {
            // For new transactions, persist the default account into the draft once accounts load
            // so the visible selection and the saved value are the same source of truth.
            viewModelScope.launch {
                observeAccounts().collect { accounts ->
                    val current = draft.value
                    if (current.accountId == null) {
                        accounts.firstOrNull { !it.isArchived }?.let { first ->
                            draft.value = current.copy(accountId = first.id)
                        }
                    }
                }
            }
        }
    }

    fun onAmountChange(value: String) {
        // Accept digits and one decimal separator (. or ,) for German input feel.
        // Store normalized dot-decimal; ignore grouping characters/spaces.
        val filtered = buildString {
            var dotSeen = false
            var decimals = 0
            for (c in value) {
                when {
                    c.isDigit() -> {
                        if (dotSeen) {
                            if (decimals < 2) {
                                append(c)
                                decimals++
                            }
                        } else {
                            append(c)
                        }
                    }
                    (c == '.' || c == ',') && !dotSeen -> {
                        append('.')
                        dotSeen = true
                    }
                    c == ' ' || c == '\u00A0' -> Unit // ignore separators/spaces
                    else -> Unit
                }
            }
        }
        draft.value = draft.value.copy(amountInput = filtered)
        error.value = null
    }

    fun onTypeChange(type: TransactionType) {
        val current = draft.value
        draft.value = current.copy(
            type = type,
            toAccountId = if (type == TransactionType.TRANSFER) current.toAccountId else null,
            categoryId = if (type == TransactionType.TRANSFER) null else current.categoryId,
        )
    }

    fun onAccountChange(id: Long) { draft.value = draft.value.copy(accountId = id) }
    fun onToAccountChange(id: Long?) { draft.value = draft.value.copy(toAccountId = id) }
    fun onCategoryChange(id: Long?) { draft.value = draft.value.copy(categoryId = id) }
    fun onNoteChange(note: String) { draft.value = draft.value.copy(note = note.take(120)) }

    fun onDateChange(date: LocalDate) {
        val t = draft.value.occurredAt.toLocalTime()
        draft.value = draft.value.copy(occurredAt = LocalDateTime.of(date, t))
    }

    fun onTimeChange(time: LocalTime) {
        val d = draft.value.occurredAt.toLocalDate()
        draft.value = draft.value.copy(occurredAt = LocalDateTime.of(d, time))
    }

    fun delete() {
        if (transactionId == null) return
        viewModelScope.launch {
            deleteTransaction.invoke(transactionId)
            deleted.value = true
        }
    }

    fun save() {
        val state = uiState.value
        val snapshot = state.draft
        val accounts = state.accounts
        viewModelScope.launch {
            saving.value = true
            error.value = null
            val result = if (transactionId == null) {
                addTransaction(snapshot, accounts)
            } else {
                updateTransaction(transactionId, snapshot, accounts)
            }
            when (result) {
                is SaveTransactionResult.Success -> saved.value = true
                is SaveTransactionResult.Error -> error.value = result.message
            }
            saving.value = false
        }
    }

    companion object {
        fun factory(
            transactionId: Long?,
            repository: TransactionRepository,
            observeAccounts: ObserveAllAccountsUseCase,
            observeCategories: ObserveCategoriesUseCase,
            addTransaction: AddTransactionUseCase,
            updateTransaction: UpdateTransactionUseCase,
            getTransaction: GetTransactionUseCase,
            deleteTransaction: DeleteTransactionUseCase,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AddEditTransactionViewModel(
                    transactionId = transactionId,
                    repository = repository,
                    observeAccounts = observeAccounts,
                    observeCategories = observeCategories,
                    addTransaction = addTransaction,
                    updateTransaction = updateTransaction,
                    getTransaction = getTransaction,
                    deleteTransaction = deleteTransaction,
                ) as T
            }
        }
    }
}
