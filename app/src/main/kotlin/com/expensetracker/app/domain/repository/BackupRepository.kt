package com.expensetracker.app.domain.repository

import com.expensetracker.app.domain.backup.BackupCounts
import com.expensetracker.app.domain.backup.BackupProgress
import com.expensetracker.app.domain.backup.BackupResult

interface BackupRepository {
    /** Current amount of data, used to show an export size/time estimate. */
    suspend fun getDataCounts(): BackupCounts

    suspend fun exportTo(
        targetUri: String,
        onProgress: suspend (BackupProgress) -> Unit,
    ): BackupResult

    suspend fun importFrom(
        sourceUri: String,
        onProgress: suspend (BackupProgress) -> Unit,
    ): BackupResult
}
