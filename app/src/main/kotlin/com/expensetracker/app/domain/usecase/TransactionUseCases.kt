package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.AccountKind
import com.expensetracker.app.domain.model.Money
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.model.TransactionDraft
import com.expensetracker.app.domain.model.TransactionType
import com.expensetracker.app.domain.repository.TransactionRepository
import java.time.LocalDateTime

sealed class SaveTransactionResult {
    data class Success(val id: Long) : SaveTransactionResult()
    data class Error(val message: String) : SaveTransactionResult()
}

/**
 * Smart defaults:
 * - Default type is EXPENSE (debit) because spending is more frequent.
 * - If the destination account is CASH and source is not CASH, treat as TRANSFER (cash withdrawal / ATM pull).
 * - If source is CASH and destination is not CASH, treat as TRANSFER (cash deposit).
 * - If both sides are non-cash accounts, treat as TRANSFER (account-to-account move).
 * - EXPENSE/INCOME require a category; TRANSFER does not.
 */
class AddTransactionUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(draft: TransactionDraft, accounts: List<Account>): SaveTransactionResult {
        return save(draft = draft, accounts = accounts, existingId = null)
    }

    private suspend fun save(draft: TransactionDraft, accounts: List<Account>, existingId: Long?): SaveTransactionResult {
        val amountMinor = Money.parseToMinor(draft.amountInput)
            ?: return SaveTransactionResult.Error("Enter a valid amount greater than 0")

        val fromAccount = accounts.firstOrNull { it.id == draft.accountId }
            ?: return SaveTransactionResult.Error("Select an account")

        val resolvedType = resolveType(draft, accounts, fromAccount)

        val toAccountId: Long? = if (resolvedType == TransactionType.TRANSFER) {
            val to = draft.toAccountId ?: return SaveTransactionResult.Error("Select a destination account")
            if (to == fromAccount.id) return SaveTransactionResult.Error("Source and destination must be different")
            if (accounts.none { it.id == to }) return SaveTransactionResult.Error("Destination account not found")
            to
        } else null

        if (resolvedType != TransactionType.TRANSFER && draft.categoryId == null) {
            return SaveTransactionResult.Error("Select a category")
        }

        val now = LocalDateTime.now()
        val tx = Transaction(
            id = existingId ?: 0L,
            type = resolvedType,
            amountMinor = amountMinor,
            accountId = fromAccount.id,
            toAccountId = toAccountId,
            categoryId = if (resolvedType == TransactionType.TRANSFER) null else draft.categoryId,
            note = draft.note.trim(),
            occurredAt = draft.occurredAt,
            createdAt = now,
        )
        val id = repository.upsertTransaction(tx)
        return SaveTransactionResult.Success(id)
    }

    private fun resolveType(draft: TransactionDraft, accounts: List<Account>, from: Account): TransactionType {
        // User explicitly chose TRANSFER -> respect it.
        if (draft.type == TransactionType.TRANSFER) return TransactionType.TRANSFER

        val to = draft.toAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
        // Smart inference: a destination account is set -> it's a movement between accounts.
        if (to != null) {
            // Cash withdrawal / deposit / account-to-account move are all transfers.
            return TransactionType.TRANSFER
        }
        // Otherwise honor the user's picked type (defaults to EXPENSE).
        return draft.type
    }
}

class UpdateTransactionUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(id: Long, draft: TransactionDraft, accounts: List<Account>): SaveTransactionResult {
        val existing = repository.getTransaction(id)
            ?: return SaveTransactionResult.Error("Transaction not found")
        // Reuse add logic by constructing via AddTransactionUseCase's rules.
        val amountMinor = Money.parseToMinor(draft.amountInput)
            ?: return SaveTransactionResult.Error("Enter a valid amount greater than 0")
        val fromAccount = accounts.firstOrNull { it.id == draft.accountId }
            ?: return SaveTransactionResult.Error("Select an account")
        val resolvedType = resolveType(draft, accounts, fromAccount)
        val toAccountId: Long? = if (resolvedType == TransactionType.TRANSFER) {
            val to = draft.toAccountId ?: return SaveTransactionResult.Error("Select a destination account")
            if (to == fromAccount.id) return SaveTransactionResult.Error("Source and destination must be different")
            if (accounts.none { it.id == to }) return SaveTransactionResult.Error("Destination account not found")
            to
        } else null
        if (resolvedType != TransactionType.TRANSFER && draft.categoryId == null) {
            return SaveTransactionResult.Error("Select a category")
        }
        val updated = existing.copy(
            type = resolvedType,
            amountMinor = amountMinor,
            accountId = fromAccount.id,
            toAccountId = toAccountId,
            categoryId = if (resolvedType == TransactionType.TRANSFER) null else draft.categoryId,
            note = draft.note.trim(),
            occurredAt = draft.occurredAt,
        )
        repository.upsertTransaction(updated)
        return SaveTransactionResult.Success(id)
    }

    private fun resolveType(draft: TransactionDraft, accounts: List<Account>, from: Account): TransactionType {
        if (draft.type == TransactionType.TRANSFER) return TransactionType.TRANSFER
        val to = draft.toAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
        if (to != null) return TransactionType.TRANSFER
        return draft.type
    }
}

/** Helper for UI to suggest a human-readable hint about the inferred type. */
fun inferTransferHint(from: Account?, to: Account?): String? {
    if (from == null || to == null) return null
    return when {
        to.kind == AccountKind.CASH && from.kind != AccountKind.CASH -> "This looks like a cash withdrawal — it will be saved as a transfer."
        from.kind == AccountKind.CASH && to.kind != AccountKind.CASH -> "This looks like a cash deposit — it will be saved as a transfer."
        else -> "Moving money between your accounts — it will be saved as a transfer."
    }
}
