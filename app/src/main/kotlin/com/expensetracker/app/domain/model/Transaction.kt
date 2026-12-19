package com.expensetracker.app.domain.model

import java.time.LocalDateTime

data class Transaction(
    val id: Long = 0,
    val type: TransactionType,
    val amountMinor: Long, // stored in minor units (paise) to avoid floating point issues
    val accountId: Long,
    val toAccountId: Long? = null, // only for TRANSFER
    val categoryId: Long? = null, // meaningful for EXPENSE/INCOME
    val note: String = "",
    val occurredAt: LocalDateTime,
    val createdAt: LocalDateTime,
)
