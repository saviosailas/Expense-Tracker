package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.first

sealed class CategoryResult {
    data class Success(val id: Long) : CategoryResult()
    data class Error(val message: String) : CategoryResult()
}

class AddCategoryUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(name: String): CategoryResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return CategoryResult.Error("Category name can't be empty")
        if (trimmed.length < 2) return CategoryResult.Error("Category name is too short")
        if (repository.observeCategories().first().any { it.name.equals(trimmed, ignoreCase = true) }) {
            return CategoryResult.Error("Category already exists")
        }
        val id = repository.upsertCategory(
            Category(name = trimmed.replaceFirstChar { it.uppercase() }, iconKey = "custom", isDefault = false)
        )
        return CategoryResult.Success(id)
    }
}

class UpdateCategoryUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(category: Category, newName: String): CategoryResult {
        if (category.isDefault) return CategoryResult.Error("Default categories can't be edited")
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return CategoryResult.Error("Category name can't be empty")
        if (trimmed.length < 2) return CategoryResult.Error("Category name is too short")
        if (repository.observeCategories().first().any { it.name.equals(trimmed, ignoreCase = true) }) {
            return CategoryResult.Error("Category already exists")
        }
        val id = repository.upsertCategory(category.copy(name = trimmed.replaceFirstChar { it.uppercase() }))
        return CategoryResult.Success(id)
    }
}

class DeleteCategoryUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(category: Category): CategoryResult {
        if (category.isDefault) return CategoryResult.Error("Default categories can't be deleted")
        if (repository.countTransactionsWithCategory(category.id) > 0) {
            return CategoryResult.Error("This category is used by transactions and can't be deleted")
        }
        repository.deleteCategory(category.id)
        return CategoryResult.Success(category.id)
    }
}
