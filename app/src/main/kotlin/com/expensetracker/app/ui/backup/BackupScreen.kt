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
                title = { Text("Sicherung & Wiederherstellung", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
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
                    title = "Privat by Design",
                    body = "Ihre Daten verlassen dieses Gerät nicht. Sicherungen werden nur an dem von Ihnen gewählten Ort gespeichert — nichts wird hochgeladen.",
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
                    title = "Zum Sicherungsformat",
                    body = "Eine komprimierte .zip-Datei mit SHA-256-Prüfsumme. Enthält jede Buchung mit Datum und Uhrzeit, Konten, Kategorien und alle Änderungen. Funktioniert für einen Monat ebenso wie für sechs Jahre Daten.",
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
            title = { Text("Sicherung importieren?") },
            text = {
                Text(
                    "Dadurch werden alle Buchungen, Konten und Kategorien auf diesem Gerät ersetzt. " +
                        "Dies kann nicht rückgängig gemacht werden. Exportieren Sie zuerst eine Sicherung, wenn Sie Ihre aktuellen Daten behalten möchten.",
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
                ) { Text("Sicherungsdatei wählen") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissImportConfirmation) { Text("Abbrechen") }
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
                Text("Daten exportieren", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "Speichern Sie eine vollständige Sicherung Ihrer Daten als .zip-Datei.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "$transactionCount Buchungen · $accountCount Konten · $categoryCount Kategorien",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Geschätzte Größe: ${estimateSize(transactionCount)} · dauert meist nur wenige Sekunden",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            FilledTonalButton(onClick = onExport, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                Text("Sicherung exportieren")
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
                Text("Daten importieren", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "Stellen Sie Buchungen, Konten und Kategorien aus einer von dieser App erstellten Sicherung wieder her.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Hinweis: Beim Import werden alle aktuellen Daten auf diesem Gerät ersetzt.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(4.dp))
            OutlinedButton(onClick = onImport, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                Text("Sicherung importieren")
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
            Text(if (state.operation == BackupOperation.EXPORT) "Sicherung wird exportiert" else "Sicherung wird importiert")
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
                        text = "${progress.percent}% · ${progress.processed} von ${progress.total} Einträgen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val eta = progress?.etaMillis
                if (eta != null && eta > 0) {
                    Text(
                        text = "Ca. ${formatEta(eta)} verbleibend",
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
                        text = "Bitte lassen Sie die App geöffnet, bis der Vorgang abgeschlossen ist.",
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
    BackupStage.PREPARING -> "Sicherung wird vorbereitet…"
    BackupStage.WRITING_ACCOUNTS -> "Konten werden gespeichert…"
    BackupStage.WRITING_CATEGORIES -> "Kategorien werden gespeichert…"
    BackupStage.WRITING_TRANSACTIONS -> "Buchungen werden gespeichert…"
    BackupStage.READING -> "Sicherungsdatei wird gelesen…"
    BackupStage.VALIDATING -> "Sicherung wird geprüft…"
    BackupStage.RESTORING -> "Daten werden wiederhergestellt…"
    BackupStage.FINALIZING -> "Wird abgeschlossen…"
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
        seconds < 60 -> "$seconds Sek."
        else -> "${seconds / 60} Min. ${seconds % 60} Sek."
    }
}
