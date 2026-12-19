package com.expensetracker.app.ui.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.expensetracker.app.domain.backup.BackupCounts
import com.expensetracker.app.domain.backup.BackupProgress
import com.expensetracker.app.domain.backup.BackupResult
import com.expensetracker.app.domain.backup.BackupStage
import com.expensetracker.app.domain.repository.BackupRepository
import com.expensetracker.app.domain.usecase.ExportBackupUseCase
import com.expensetracker.app.domain.usecase.ImportBackupUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BackupOperation { EXPORT, IMPORT }

data class BackupUiState(
    val counts: BackupCounts = BackupCounts(0, 0, 0),
    val operation: BackupOperation? = null,
    val progress: BackupProgress? = null,
    val message: String? = null,
    val isConfirmingImport: Boolean = false,
) {
    val isBusy: Boolean get() = operation != null
}

class BackupViewModel(
    private val repository: BackupRepository,
    private val exportBackup: ExportBackupUseCase,
    private val importBackup: ImportBackupUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    init {
        refreshCounts()
    }

    private fun refreshCounts() {
        viewModelScope.launch {
            try {
                val counts = repository.getDataCounts()
                _uiState.update { it.copy(counts = counts) }
            } catch (_: Exception) {
                // Counts are only an estimate; keep the previous value.
            }
        }
    }

    fun exportTo(uriString: String) {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                operation = BackupOperation.EXPORT,
                progress = BackupProgress(BackupStage.PREPARING),
                message = null,
            )
        }
        viewModelScope.launch {
            val result = exportBackup(uriString) { progress ->
                _uiState.update { it.copy(progress = progress) }
            }
            _uiState.update { it.copy(operation = null, progress = null) }
            when (result) {
                is BackupResult.ExportSuccess -> {
                    val size = formatSize(result.sizeBytes)
                    _uiState.update {
                        it.copy(
                            message = "Backup saved: ${result.counts.transactions} transactions, $size",
                        )
                    }
                }
                is BackupResult.Error -> _uiState.update { it.copy(message = "Export failed: ${result.message}") }
                else -> Unit
            }
        }
    }

    fun requestImport() {
        _uiState.update { it.copy(isConfirmingImport = true) }
    }

    fun dismissImportConfirmation() {
        _uiState.update { it.copy(isConfirmingImport = false) }
    }

    fun importFrom(uriString: String) {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                isConfirmingImport = false,
                operation = BackupOperation.IMPORT,
                progress = BackupProgress(BackupStage.READING),
                message = null,
            )
        }
        viewModelScope.launch {
            val result = importBackup(uriString) { progress ->
                _uiState.update { it.copy(progress = progress) }
            }
            _uiState.update { it.copy(operation = null, progress = null) }
            when (result) {
                is BackupResult.ImportSuccess -> {
                    refreshCounts()
                    _uiState.update {
                        it.copy(
                            message = "Restored: ${result.counts.transactions} transactions, " +
                                "${result.counts.accounts} accounts, ${result.counts.categories} categories",
                        )
                    }
                }
                is BackupResult.Error -> _uiState.update { it.copy(message = "Import failed: ${result.message}") }
                else -> Unit
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    companion object {
        fun factory(
            repository: BackupRepository,
            exportBackup: ExportBackupUseCase,
            importBackup: ImportBackupUseCase,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BackupViewModel(repository, exportBackup, importBackup) as T
            }
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
    else -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
}
