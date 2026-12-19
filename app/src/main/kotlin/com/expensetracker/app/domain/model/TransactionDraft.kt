package com.expensetracker.app.domain.model

import java.time.LocalDateTime

/**
 * User input for creating/updating a transaction. Validation happens in use cases.
 */
data class TransactionDraft(
    val type: TransactionType = TransactionType.EXPENSE,
    val amountInput: String = "",
    val accountId: Long? = null,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val note: String = "",
    val occurredAt: LocalDateTime = LocalDateTime.now(),
)
