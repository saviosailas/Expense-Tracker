package com.expensetracker.app.domain.model

data class Category(
    val id: Long = 0,
    val name: String,
    val iconKey: String = "other",
    val isDefault: Boolean = false,
)
