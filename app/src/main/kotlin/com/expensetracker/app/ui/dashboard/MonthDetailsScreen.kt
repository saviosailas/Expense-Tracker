package com.expensetracker.app.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.expensetracker.app.domain.model.AccountBalance
import com.expensetracker.app.domain.model.AccountKind
import com.expensetracker.app.domain.model.Money
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.model.TransactionType
import com.expensetracker.app.ui.util.label
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthDetailsScreen(
    state: MonthDetailsUiState,
    onBack: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
) {
    var showOtherBalances by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Monthly details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MonthSelectorWithPicker(
                    month = state.selectedMonth,
                    onPrev = onPrevMonth,
                    onNext = onNextMonth,
                    onSelectMonth = onSelectMonth,
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.selectedMonth.label(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Stat("Spent", Money.format(state.summary.totalExpenseMinor), Modifier.weight(1f))
                            Stat("Income", Money.format(state.summary.totalIncomeMinor), Modifier.weight(1f))
                        }
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Net", style = MaterialTheme.typography.labelLarge)
                            Text(Money.format(state.summary.netMinor), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                BalanceCard(
                    cashBalanceMinor = state.cashBalanceMinor,
                    bankBalanceMinor = state.bankBalanceMinor,
                    otherBalances = state.otherBalances,
                    showOtherBalances = showOtherBalances,
                    onToggleOthers = { showOtherBalances = !showOtherBalances },
                )
            }

            if (state.summary.byCategory.isNotEmpty()) {
                item { CategoryCard(state) }
            }

            item {
                Text(
                    "Transactions (${state.transactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (state.transactions.isEmpty()) {
                item {
                    Text(
                        "No transactions for this month.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(state.transactions, key = { it.id }) { tx ->
                    TransactionDetailRow(
                        tx = tx,
                        accountName = state.accounts.firstOrNull { it.id == tx.accountId }?.name ?: "Account",
                        toAccountName = tx.toAccountId?.let { id -> state.accounts.firstOrNull { it.id == id }?.name },
                        categoryName = tx.categoryId?.let { id -> state.categories.firstOrNull { it.id == id }?.name },
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthSelectorWithPicker(
    month: YearMonth,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
) {
    var showMonthPicker by remember { mutableStateOf(false) }
    var showYearPicker by remember { mutableStateOf(false) }
    val currentYear = YearMonth.now().year
    val years = remember(currentYear) { ((currentYear - 10)..(currentYear + 1)).toList().reversed() }
    val months = remember { (1..12).toList() }
    val monthName = remember(month.month) {
        month.format(DateTimeFormatter.ofPattern("LLLL", Locale.getDefault()))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onPrev) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                TextButton(onClick = { showMonthPicker = true }) {
                    Text(monthName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose month")
                }
                DropdownMenu(expanded = showMonthPicker, onDismissRequest = { showMonthPicker = false }) {
                    months.forEach { m ->
                        val label = YearMonth.of(month.year, m).format(DateTimeFormatter.ofPattern("LLLL", Locale.getDefault()))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    fontWeight = if (m == month.monthValue) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            onClick = {
                                onSelectMonth(YearMonth.of(month.year, m))
                                showMonthPicker = false
                            },
                        )
                    }
                }
            }
            Box {
                TextButton(onClick = { showYearPicker = true }) {
                    Text(month.year.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose year")
                }
                DropdownMenu(expanded = showYearPicker, onDismissRequest = { showYearPicker = false }) {
                    years.forEach { y ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = y.toString(),
                                    fontWeight = if (y == month.year) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            onClick = {
                                onSelectMonth(YearMonth.of(y, month.monthValue))
                                showYearPicker = false
                            },
                        )
                    }
                }
            }
        }
        FilledTonalIconButton(onClick = onNext) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Next month")
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BalanceCard(
    cashBalanceMinor: Long,
    bankBalanceMinor: Long,
    otherBalances: List<AccountBalance>,
    showOtherBalances: Boolean,
    onToggleOthers: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Balances", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Cash and bank only. FD/others stay separate.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BalanceRow(Icons.Default.Wallet, "Cash in hand", Money.format(cashBalanceMinor))
            HorizontalDivider()
            BalanceRow(Icons.Default.AccountBalance, "Bank account", Money.format(bankBalanceMinor))
            if (otherBalances.isNotEmpty()) {
                OutlinedButton(onClick = onToggleOthers, modifier = Modifier.fillMaxWidth()) {
                    Icon(if (showOtherBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (showOtherBalances) "Hide FD / other accounts" else "Show FD / other accounts")
                }
                AnimatedVisibility(visible = showOtherBalances, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        otherBalances.forEach { item ->
                            BalanceRow(
                                if (item.account.kind == AccountKind.SAVINGS) Icons.Default.Savings else Icons.Default.AccountBalance,
                                "${item.account.name} · ${item.account.kind.label}",
                                Money.format(item.balanceMinor),
                                subtle = true,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, amount: String, subtle: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = if (subtle) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(amount, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CategoryCard(state: MonthDetailsUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Spending by category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            state.summary.byCategory.forEach { item ->
                val name = item.category?.name ?: "Uncategorized"
                val total = state.summary.totalExpenseMinor.coerceAtLeast(1)
                val fraction = item.totalMinor.toFloat() / total.toFloat()
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, modifier = Modifier.width(96.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(Money.format(item.totalMinor), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun TransactionDetailRow(
    tx: Transaction,
    accountName: String,
    toAccountName: String?,
    categoryName: String?,
) {
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.getDefault()) }
    val (label, amountColor) = when (tx.type) {
        TransactionType.EXPENSE -> "Expense" to MaterialTheme.colorScheme.error
        TransactionType.INCOME -> "Income" to MaterialTheme.colorScheme.primary
        TransactionType.TRANSFER -> "Transfer" to MaterialTheme.colorScheme.tertiary
    }
    val sign = when (tx.type) {
        TransactionType.EXPENSE -> "-"
        TransactionType.INCOME -> "+"
        TransactionType.TRANSFER -> ""
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = categoryName ?: label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$sign${Money.format(tx.amountMinor)}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = amountColor,
                )
            }
            val accountLine = if (toAccountName != null) "$accountName → $toAccountName" else accountName
            Text(
                text = "$accountLine • ${tx.occurredAt.format(dateFormatter)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (tx.note.isNotBlank()) {
                Text(
                    text = tx.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
