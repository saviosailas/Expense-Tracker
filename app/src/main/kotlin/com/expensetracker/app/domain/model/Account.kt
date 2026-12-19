package com.expensetracker.app.domain.model

data class Account(
    val id: Long = 0,
    val name: String,
    val kind: AccountKind,
    val isArchived: Boolean = false,
)
