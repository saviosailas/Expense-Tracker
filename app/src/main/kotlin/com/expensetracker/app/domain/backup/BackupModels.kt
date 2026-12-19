package com.expensetracker.app.domain.backup

enum class BackupStage(val label: String) {
    PREPARING("Preparing backup"),
    WRITING_ACCOUNTS("Writing accounts"),
    WRITING_CATEGORIES("Writing categories"),
    WRITING_TRANSACTIONS("Writing transactions"),
    READING("Reading backup"),
    VALIDATING("Validating backup"),
    RESTORING("Restoring data"),
    FINALIZING("Finishing"),
}

data class BackupProgress(
    val stage: BackupStage,
    val processed: Long = 0,
    val total: Long = 0,
    val etaMillis: Long? = null,
) {
    val percent: Int
        get() = if (total <= 0) 0 else ((processed * 100) / total).toInt().coerceIn(0, 100)
}

data class BackupCounts(
    val transactions: Int,
    val accounts: Int,
    val categories: Int,
)

sealed interface BackupResult {
    data class ExportSuccess(val counts: BackupCounts, val sizeBytes: Long) : BackupResult
    data class ImportSuccess(val counts: BackupCounts) : BackupResult
    data class Error(val message: String) : BackupResult
}
