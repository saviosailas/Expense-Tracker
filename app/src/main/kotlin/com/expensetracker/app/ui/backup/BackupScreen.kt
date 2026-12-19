package com.expensetracker.app.ui.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expensetracker.app.domain.backup.BackupStage
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    viewModel: BackupViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri: Uri? ->
        if (uri != null) viewModel.exportTo(uri.toString())
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.importFrom(uri.toString())
    }

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup & restore", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            item {
                InfoCard(
                    icon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    title = "Private by design",
                    body = "Your data never leaves this device. Backups are written only to the location you choose — nothing is uploaded.",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                )
            }

            item {
                ExportCard(
                    transactionCount = state.counts.transactions,
                    accountCount = state.counts.accounts,
                    categoryCount = state.counts.categories,
                    enabled = !state.isBusy,
                    onExport = {
                        val timestamp = LocalDateTime.now()
                            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm"))
                        exportLauncher.launch("expense-tracker-backup_$timestamp.zip")
                    },
                )
            }

            item {
                ImportCard(
                    enabled = !state.isBusy,
                    onImport = { viewModel.requestImport() },
                )
            }

            item {
                InfoCard(
                    icon = { Icon(Icons.Default.Info, contentDescription = null) },
                    title = "About the backup format",
                    body = "A compressed .zip file with a SHA-256 checksum. It includes every transaction with its exact date and time, accounts, categories and any edits. Works the same for a month or six years of data.",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (state.isConfirmingImport) {
        AlertDialog(
            onDismissRequest = viewModel::dismissImportConfirmation,
            icon = { Icon(Icons.Default.FileDownload, contentDescription = null) },
            title = { Text("Import backup?") },
            text = {
                Text(
                    "This will replace all transactions, accounts and categories currently on this device. " +
                        "This can't be undone. Export a backup first if you want to keep your current data.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissImportConfirmation()
                        importLauncher.launch(
                            arrayOf("application/zip", "application/octet-stream", "*/*"),
                        )
                    },
                ) { Text("Choose backup file") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissImportConfirmation) { Text("Cancel") }
            },
        )
    }

    if (state.isBusy) {
        ProgressDialog(state)
    }
}

@Composable
private fun ExportCard(
    transactionCount: Int,
    accountCount: Int,
    categoryCount: Int,
    enabled: Boolean,
    onExport: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.FileUpload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.size(12.dp))
                Text("Export data", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "Save a complete backup of your data as a .zip file.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "$transactionCount transactions · $accountCount accounts · $categoryCount categories",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Estimated size: ${estimateSize(transactionCount)} · usually finishes in a few seconds",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            FilledTonalButton(onClick = onExport, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                Text("Export backup")
            }
        }
    }
}

@Composable
private fun ImportCard(enabled: Boolean, onImport: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.FileDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.size(12.dp))
                Text("Import data", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "Restore transactions, accounts and categories from a backup file created by this app.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Warning: importing replaces all current data on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(4.dp))
            OutlinedButton(onClick = onImport, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                Text("Import backup")
            }
        }
    }
}

@Composable
private fun InfoCard(
    icon: @Composable () -> Unit,
    title: String,
    body: String,
    containerColor: androidx.compose.ui.graphics.Color,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon()
                Spacer(Modifier.size(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ProgressDialog(state: BackupUiState) {
    val progress = state.progress
    val isIndeterminate = progress == null || progress.total <= 0

    AlertDialog(
        onDismissRequest = {},
        icon = {
            Icon(
                if (state.operation == BackupOperation.EXPORT) Icons.Default.FileUpload else Icons.Default.FileDownload,
                contentDescription = null,
            )
        },
        title = {
            Text(if (state.operation == BackupOperation.EXPORT) "Exporting backup" else "Importing backup")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stageLabel(progress?.stage ?: BackupStage.PREPARING),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (isIndeterminate) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(
                        progress = { progress.percent / 100f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "${progress.percent}% · ${progress.processed} of ${progress.total} records",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val eta = progress?.etaMillis
                if (eta != null && eta > 0) {
                    Text(
                        text = "About ${formatEta(eta)} remaining",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CloudOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = "Please keep the app open until it finishes.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {},
    )
}

private fun stageLabel(stage: BackupStage): String = when (stage) {
    BackupStage.PREPARING -> "Preparing your backup…"
    BackupStage.WRITING_ACCOUNTS -> "Saving accounts…"
    BackupStage.WRITING_CATEGORIES -> "Saving categories…"
    BackupStage.WRITING_TRANSACTIONS -> "Saving transactions…"
    BackupStage.READING -> "Reading backup file…"
    BackupStage.VALIDATING -> "Checking backup integrity…"
    BackupStage.RESTORING -> "Restoring your data…"
    BackupStage.FINALIZING -> "Finishing up…"
}

private fun estimateSize(transactions: Int): String {
    val bytes = 2_000L + transactions * 220L
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "~${(bytes / 1024.0).roundToInt()} KB"
        else -> "~${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
    }
}

private fun formatEta(millis: Long): String {
    val seconds = (millis / 1000.0).roundToInt().coerceAtLeast(1)
    return when {
        seconds < 60 -> "$seconds sec"
        else -> "${seconds / 60} min ${seconds % 60} sec"
    }
}
