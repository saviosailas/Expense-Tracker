package com.expensetracker.app.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.model.Money
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(
    state: ActivityUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onTypeFilterChange: (TransactionType?) -> Unit,
    onDateSelected: (LocalDate?) -> Unit,
    onEditTransaction: (Long) -> Unit,
    onClearFilters: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Activity", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search transactions") },
                    placeholder = { Text("Note, account, category, amount") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.typeFilter == null,
                        onClick = { onTypeFilterChange(null) },
                        label = { Text("All") },
                    )
                    FilterChip(
                        selected = state.typeFilter == TransactionType.EXPENSE,
                        onClick = { onTypeFilterChange(if (state.typeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE) },
                        label = { Text("Spent") },
                    )
                    FilterChip(
                        selected = state.typeFilter == TransactionType.INCOME,
                        onClick = { onTypeFilterChange(if (state.typeFilter == TransactionType.INCOME) null else TransactionType.INCOME) },
                        label = { Text("Income") },
                    )
                    FilterChip(
                        selected = state.typeFilter == TransactionType.TRANSFER,
                        onClick = { onTypeFilterChange(if (state.typeFilter == TransactionType.TRANSFER) null else TransactionType.TRANSFER) },
                        label = { Text("Transfer") },
                    )
                }
            }

            item {
                SummaryCard(state = state, onClearFilters = onClearFilters)
            }

            if (state.selectedDate != null) {
                item {
                    FilterChip(
                        selected = true,
                        onClick = { onDateSelected(null) },
                        label = { Text("Date: ${dayLabel(state.selectedDate)}") },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                }
            }

            if (state.dayActivities.isEmpty()) {
                item {
                    Text(
                        "No matching transactions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                var currentMonth: YearMonth? = null
                state.dayActivities.forEach { day ->
                    val month = YearMonth.from(day.date)
                    if (month != currentMonth) {
                        currentMonth = month
                        item(key = "month-$month") {
                            Text(
                                monthLabel(month),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                    item(key = "day-${day.date}") {
                        DayActivityCard(
                            day = day,
                            selected = state.selectedDate == day.date,
                            onClick = { onDateSelected(day.date) },
                            accounts = state.accounts,
                            categories = state.categories,
                            onEditTransaction = onEditTransaction,
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun SummaryCard(state: ActivityUiState, onClearFilters: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Activity map", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Days with transactions. Tap a day to focus it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.query.isNotBlank() || state.typeFilter != null || state.selectedDate != null) {
                    IconButton(onClick = onClearFilters) {
                        Icon(Icons.Default.Close, contentDescription = "Clear filters")
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                SummaryMini("Entries", state.filteredTransactions.size.toString())
                SummaryMini("Spent", Money.format(state.totalExpenseMinor))
                SummaryMini("Income", Money.format(state.totalIncomeMinor))
            }
            Text(
                "${state.dayActivities.size} active days across ${state.monthsWithActivity.size} months",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SummaryMini(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun DayActivityCard(
    day: DayActivity,
    selected: Boolean,
    onClick: () -> Unit,
    accounts: List<Account>,
    categories: List<Category>,
    onEditTransaction: (Long) -> Unit,
) {
    val container = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = container),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(10.dp).clip(CircleShape)
                        .background(
                            when {
                                day.expenseMinor > day.incomeMinor -> MaterialTheme.colorScheme.error
                                day.incomeMinor > 0 -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.tertiary
                            }
                        )
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(dayLabel(day.date), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${day.count} ${if (day.count == 1) "transaction" else "transactions"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (day.expenseMinor > 0) {
                        Text("-${Money.format(day.expenseMinor)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.error)
                    }
                    if (day.incomeMinor > 0) {
                        Text("+${Money.format(day.incomeMinor)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            if (selected) {
                HorizontalDivider()
                day.transactions.forEach { tx ->
                    TransactionRow(tx, accounts, categories, onClick = { onEditTransaction(tx.id) })
                }
            } else {
                Text(
                    day.transactions.take(2).joinToString(" · ") { tx -> previewText(tx, categories) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TransactionRow(
    tx: Transaction,
    accounts: List<Account>,
    categories: List<Category>,
    onClick: () -> Unit,
) {
    val accountName = accounts.firstOrNull { it.id == tx.accountId }?.name ?: "Account"
    val toAccountName = tx.toAccountId?.let { id -> accounts.firstOrNull { it.id == id }?.name }
    val categoryName = tx.categoryId?.let { id -> categories.firstOrNull { it.id == id }?.name }
    val (label, amountColor, sign) = when (tx.type) {
        TransactionType.EXPENSE -> Triple(categoryName ?: "Expense", MaterialTheme.colorScheme.error, "-")
        TransactionType.INCOME -> Triple(categoryName ?: "Income", MaterialTheme.colorScheme.primary, "+")
        TransactionType.TRANSFER -> Triple("Transfer", MaterialTheme.colorScheme.tertiary, "")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val line = if (toAccountName != null) "$accountName → $toAccountName" else accountName
            val note = if (tx.note.isNotBlank()) " • ${tx.note}" else ""
            Text(line + note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text("$sign${Money.format(tx.amountMinor)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = amountColor)
    }
}

private fun previewText(tx: Transaction, categories: List<Category>): String {
    val name = when (tx.type) {
        TransactionType.EXPENSE, TransactionType.INCOME -> tx.categoryId?.let { id -> categories.firstOrNull { it.id == id }?.name }
        TransactionType.TRANSFER -> "Transfer"
    } ?: if (tx.type == TransactionType.INCOME) "Income" else "Expense"
    return if (tx.note.isNotBlank()) tx.note else name
}

private fun dayLabel(date: LocalDate): String {
    val locale = Locale.getDefault()
    return date.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", locale))
}

private fun monthLabel(month: YearMonth): String {
    val locale = Locale.getDefault()
    return month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
}
