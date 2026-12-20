package com.expensetracker.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.AccountBalance
import com.expensetracker.app.domain.model.AccountKind
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.model.Money
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.model.TransactionType
import com.expensetracker.app.ui.util.label
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var showAllBalances by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Expense Tracker", fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add") },
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MonthSelector(
                    label = state.selectedMonth.label(),
                    onPrev = onPrevMonth,
                    onNext = onNextMonth,
                )
            }
            item {
                MonthOverviewCard(
                    state = state,
                    expanded = showDetails,
                    onToggle = { showDetails = !showDetails },
                    showAllBalances = showAllBalances,
                    onToggleOthers = { showAllBalances = !showAllBalances },
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Transactions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${state.transactions.size} items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (state.transactions.isEmpty()) {
                item {
                    EmptyState()
                }
            } else {
                items(state.transactions, key = { it.id }) { tx ->
                    TransactionRow(
                        tx = tx,
                        accountName = state.accounts.nameFor(tx.accountId),
                        toAccountName = tx.toAccountId?.let { state.accounts.nameFor(it) },
                        categoryName = tx.categoryId?.let { id -> state.categories.categoryNameFor(id) },
                        onClick = { onEdit(tx.id) },
                        onDelete = { onDelete(tx.id) },
                    )
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun MonthSelector(label: String, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onPrev) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month")
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
        )
        FilledTonalIconButton(onClick = onNext) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Next month")
        }
    }
}

@Composable
private fun MonthOverviewCard(
    state: DashboardUiState,
    expanded: Boolean,
    onToggle: () -> Unit,
    showAllBalances: Boolean,
    onToggleOthers: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable(onClick = onToggle),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "This month",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OverviewStat(
                    modifier = Modifier.weight(1f),
                    label = "Spent",
                    value = maskedAmount(Money.format(state.summary.totalExpenseMinor), expanded),
                )
                OverviewStat(
                    modifier = Modifier.weight(1f),
                    label = "Income",
                    value = maskedAmount(Money.format(state.summary.totalIncomeMinor), expanded),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Net", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(
                    text = maskedAmount(Money.format(state.summary.netMinor), expanded),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            // Swipe/touch affordance hint (subtle). Whole card is tappable.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.35f))
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                    Text(
                        "Balances",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    BalanceOverviewContent(
                        cashBalanceMinor = state.cashBalanceMinor,
                        bankBalanceMinor = state.bankBalanceMinor,
                        otherBalances = state.otherBalances,
                        showAllBalances = showAllBalances,
                        onToggleOthers = onToggleOthers,
                        onSurface = MaterialTheme.colorScheme.onPrimaryContainer,
                    )

                    if (state.summary.byCategory.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                        Text(
                            "Spending by category",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        CategoryBreakdownContent(state = state, onSurface = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewStat(modifier: Modifier, label: String, value: String) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

private fun maskedAmount(value: String, revealed: Boolean): String = if (revealed) value else "₹••••"

@Composable
private fun BalanceOverviewContent(
    cashBalanceMinor: Long,
    bankBalanceMinor: Long,
    otherBalances: List<AccountBalance>,
    showAllBalances: Boolean,
    onToggleOthers: () -> Unit,
    onSurface: androidx.compose.ui.graphics.Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Cash and bank only. FD/others stay separate.",
            style = MaterialTheme.typography.bodySmall,
            color = onSurface.copy(alpha = 0.8f),
        )
        BalanceRow(
            icon = { Icon(Icons.Default.Wallet, contentDescription = null, tint = onSurface) },
            label = "Cash in hand",
            amount = Money.format(cashBalanceMinor),
            onSurface = onSurface,
        )
        HorizontalDivider(color = onSurface.copy(alpha = 0.2f))
        BalanceRow(
            icon = { Icon(Icons.Default.AccountBalance, contentDescription = null, tint = onSurface) },
            label = "Bank account",
            amount = Money.format(bankBalanceMinor),
            onSurface = onSurface,
        )

        if (otherBalances.isNotEmpty()) {
            OutlinedButton(onClick = onToggleOthers, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    if (showAllBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(if (showAllBalances) "Hide FD / other accounts" else "Show FD / other accounts")
            }
            AnimatedVisibility(visible = showAllBalances, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    otherBalances.forEach { item ->
                        BalanceRow(
                            icon = {
                                Icon(
                                    if (item.account.kind == AccountKind.SAVINGS) Icons.Default.Savings else Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = onSurface.copy(alpha = 0.9f),
                                )
                            },
                            label = "${item.account.name} · ${item.account.kind.label}",
                            amount = Money.format(item.balanceMinor),
                            subtle = true,
                            onSurface = onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceRow(
    icon: @Composable () -> Unit,
    label: String,
    amount: String,
    subtle: Boolean = false,
    onSurface: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (subtle) onSurface.copy(alpha = 0.8f) else onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = amount,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = onSurface,
        )
    }
}


@Composable
private fun CategoryBreakdownContent(state: DashboardUiState, onSurface: androidx.compose.ui.graphics.Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        state.summary.byCategory.forEach { item ->
            val name = item.category?.name ?: "Uncategorized"
            val total = state.summary.totalExpenseMinor.coerceAtLeast(1)
            val fraction = item.totalMinor.toFloat() / total.toFloat()
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(name, modifier = Modifier.width(96.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = onSurface)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(onSurface.copy(alpha = 0.15f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(onSurface.copy(alpha = 0.85f))
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(Money.format(item.totalMinor), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = onSurface)
            }
        }
    }
}

@Composable
private fun TransactionRow(
    tx: Transaction,
    accountName: String,
    toAccountName: String?,
    categoryName: String?,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val (icon, tint, prefix) = when (tx.type) {
        TransactionType.EXPENSE -> Triple(Icons.Default.SouthWest, MaterialTheme.colorScheme.error, "-")
        TransactionType.INCOME -> Triple(Icons.Default.NorthEast, MaterialTheme.colorScheme.tertiary, "+")
        TransactionType.TRANSFER -> Triple(Icons.Default.SwapHoriz, MaterialTheme.colorScheme.primary, "")
    }
    val title = when (tx.type) {
        TransactionType.TRANSFER -> "$accountName → ${toAccountName ?: "Account"}"
        else -> categoryName ?: "Uncategorized"
    }
    val subtitle = when (tx.type) {
        TransactionType.TRANSFER -> tx.note.ifBlank { "Transfer" }
        else -> buildString {
            append(accountName)
            if (tx.note.isNotBlank()) {
                append(" • ")
                append(tx.note)
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    tx.occurredAt.format(DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.getDefault())),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = prefix + Money.format(tx.amountMinor),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tint,
                )
                IconButton(onClick = {
                    if (confirmDelete) onDelete() else confirmDelete = true
                }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete",
                        tint = if (confirmDelete) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (confirmDelete) {
                    Text("Tap again", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("No transactions this month", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "Tap + Add to record a payment, cash withdrawal, or transfer.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun List<Account>.nameFor(id: Long): String = firstOrNull { it.id == id }?.name ?: "Account"
private fun List<Category>.categoryNameFor(id: Long): String = firstOrNull { it.id == id }?.name ?: "Other"
