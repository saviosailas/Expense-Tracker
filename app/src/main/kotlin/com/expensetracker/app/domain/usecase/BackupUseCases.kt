package com.expensetracker.app.domain.usecase

import com.expensetracker.app.domain.backup.BackupProgress
import com.expensetracker.app.domain.backup.BackupResult
import com.expensetracker.app.domain.repository.BackupRepository

class ExportBackupUseCase(private val repository: BackupRepository) {
    suspend operator fun invoke(
        targetUri: String,
        onProgress: suspend (BackupProgress) -> Unit,
    ): BackupResult = try {
        repository.exportTo(targetUri, onProgress)
    } catch (e: Exception) {
        BackupResult.Error(e.message ?: "Export failed")
    }
}

class ImportBackupUseCase(private val repository: BackupRepository) {
    suspend operator fun invoke(
        sourceUri: String,
        onProgress: suspend (BackupProgress) -> Unit,
    ): BackupResult = try {
        repository.importFrom(sourceUri, onProgress)
    } catch (e: Exception) {
        BackupResult.Error(e.message ?: "Import failed")
    }
}
