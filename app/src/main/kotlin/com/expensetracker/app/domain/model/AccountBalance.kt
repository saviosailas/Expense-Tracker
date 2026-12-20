package com.expensetracker.app.domain.model

data class AccountBalance(
    val account: Account,
    val balanceMinor: Long,
)
