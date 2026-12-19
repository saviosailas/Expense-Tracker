package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow

class ObserveCategoriesUseCase(private val repository: TransactionRepository) {
    operator fun invoke(): Flow<List<Category>> = repository.observeCategories()
}
