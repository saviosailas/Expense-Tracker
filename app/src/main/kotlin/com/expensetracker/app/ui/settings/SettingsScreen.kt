package com.expensetracker.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.AccountKind
import com.expensetracker.app.domain.model.Category

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onAddCategory: (String) -> Unit,
    onRenameCategory: (Category, String) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    onAddAccount: (String, AccountKind) -> Unit,
    onUpdateAccount: (Account, String, AccountKind) -> Unit,
    onArchiveAccount: (Account) -> Unit,
    onMessageShown: () -> Unit,
    onOpenBackup: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddCategory by remember { mutableStateOf(false) }
    var editCategory by remember { mutableStateOf<Category?>(null) }
    var showAddAccount by remember { mutableStateOf(false) }
    var editAccount by remember { mutableStateOf<Account?>(null) }

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onMessageShown()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SectionHeader(title = "Accounts", subtitle = "Add bank, card, cash or other accounts. These appear when adding transactions.", onAdd = { showAddAccount = true }) }
            items(state.accounts, key = { "acc-${it.id}" }) { account ->
                AccountRow(
                    account = account,
                    onEdit = { editAccount = account },
                    onArchive = { onArchiveAccount(account) },
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
            item { SectionHeader(title = "Categories", subtitle = "Default categories are locked. You can add your own and edit or delete them.", onAdd = { showAddCategory = true }) }
            items(state.categories, key = { "cat-${it.id}" }) { category ->
                CategoryRow(
                    category = category,
                    onEdit = { editCategory = category },
                    onDelete = { onDeleteCategory(category) },
                )
            }
            item { Spacer(Modifier.height(12.dp)) }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    onClick = onOpenBackup,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null)
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Backup & restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Export or import all your data",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAddCategory) {
        CategoryDialog(
            title = "Add category",
            initialName = "",
            confirmLabel = "Add",
            onDismiss = { showAddCategory = false },
            onConfirm = { name -> onAddCategory(name); showAddCategory = false },
        )
    }
    editCategory?.let { cat ->
        CategoryDialog(
            title = "Rename category",
            initialName = cat.name,
            confirmLabel = "Save",
            onDismiss = { editCategory = null },
            onConfirm = { name -> onRenameCategory(cat, name); editCategory = null },
        )
    }
    if (showAddAccount) {
        AccountDialog(
            title = "Add account",
            initialName = "",
            initialKind = AccountKind.BANK,
            confirmLabel = "Add",
            onDismiss = { showAddAccount = false },
            onConfirm = { name, kind -> onAddAccount(name, kind); showAddAccount = false },
        )
    }
    editAccount?.let { acc ->
        AccountDialog(
            title = "Edit account",
            initialName = acc.name,
            initialKind = acc.kind,
            confirmLabel = "Save",
            onDismiss = { editAccount = null },
            onConfirm = { name, kind -> onUpdateAccount(acc, name, kind); editAccount = null },
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String, onAdd: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onAdd) { Icon(Icons.Default.Add, contentDescription = "Add $title") }
    }
}

@Composable
private fun AccountRow(account: Account, onEdit: () -> Unit, onArchive: () -> Unit) {
    var confirmArchive by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(account.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(account.kind.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (confirmArchive) Text("Tap delete again to archive", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit account") }
            IconButton(onClick = { if (confirmArchive) onArchive() else confirmArchive = true }) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Archive account", tint = if (confirmArchive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CategoryRow(category: Category, onEdit: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(category.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(if (category.isDefault) "Default" else "Custom", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (confirmDelete) Text("Tap delete again to remove", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
            if (category.isDefault) {
                Icon(Icons.Default.Lock, contentDescription = "Default category (locked)", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp).size(20.dp))
            } else {
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit category") }
                IconButton(onClick = { if (confirmDelete) onDelete() else confirmDelete = true }) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete category", tint = if (confirmDelete) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CategoryDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Category name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(name) }) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountDialog(
    title: String,
    initialName: String,
    initialKind: AccountKind,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, AccountKind) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var kind by remember { mutableStateOf(initialKind) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account name (e.g. HDFC Credit Card)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Account type", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccountKind.entries.forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.label) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(name, kind) }) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
