package com.expensetracker.app.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.expensetracker.app.domain.model.MonthlySummary
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.model.TransactionType
import com.expensetracker.app.ui.util.label
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private const val MONTH_PAGER_START = 1200

private fun monthForPage(page: Int): YearMonth {
    val base = YearMonth.now()
    return base.plusMonths((page - MONTH_PAGER_START).toLong())
}

private fun pageForMonth(month: YearMonth): Int {
    val base = YearMonth.now()
    val diff = (month.year - base.year) * 12 + (month.monthValue - base.monthValue)
    return MONTH_PAGER_START + diff
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthDetailsScreen(
    state: MonthDetailsUiState,
    onBack: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
    onEditTransaction: (Long) -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = pageForMonth(state.selectedMonth)) { 2401 }
    val currentMonth by rememberUpdatedState(state.selectedMonth)
    val latestOnSelectMonth by rememberUpdatedState(onSelectMonth)

    LaunchedEffect(currentMonth) {
        val target = pageForMonth(currentMonth)
        if (pagerState.currentPage != target) {
            if (abs(pagerState.currentPage - target) > 1) {
                pagerState.scrollToPage(target)
            } else {
                pagerState.animateScrollToPage(target)
            }
        }
    }
    LaunchedEffect(pagerState.settledPage) {
        val month = monthForPage(pagerState.settledPage)
        if (month != currentMonth) latestOnSelectMonth(month)
    }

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            MonthYearSelectors(
                month = state.selectedMonth,
                onSelectMonth = onSelectMonth,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val pageMonth = monthForPage(page)
                val isSelected = pageMonth == state.selectedMonth
                MonthDetailsPage(
                    state = if (isSelected) state else state.copy(
                        selectedMonth = pageMonth,
                        summary = MonthlySummary(pageMonth, 0, 0, 0, emptyList()),
                        transactions = emptyList(),
                    ),
                    showCurrentValues = isSelected,
                    onEditTransaction = onEditTransaction,
                )
            }
        }
    }
}

@Composable
private fun MonthDetailsPage(
    state: MonthDetailsUiState,
    showCurrentValues: Boolean,
    onEditTransaction: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = state.selectedMonth.label(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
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
                        Stat("Spent", if (showCurrentValues) Money.format(state.summary.totalExpenseMinor) else "—", Modifier.weight(1f))
                        Stat("Income", if (showCurrentValues) Money.format(state.summary.totalIncomeMinor) else "—", Modifier.weight(1f))
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Net", style = MaterialTheme.typography.labelLarge)
                        Text(if (showCurrentValues) Money.format(state.summary.netMinor) else "—", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            BalanceCard(
                cashBalanceMinor = state.cashBalanceMinor,
                bankBalanceMinor = state.bankBalanceMinor,
                otherBalances = state.otherBalances,
            )
        }

        if (showCurrentValues && state.summary.byCategory.isNotEmpty()) {
            item { CategoryCard(state) }
        }

        item {
            Text(
                "Transactions (${if (showCurrentValues) state.transactions.size else 0})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (!showCurrentValues || state.transactions.isEmpty()) {
            item {
                Text(
                    if (showCurrentValues) "No transactions for this month." else "Swipe to load this month.",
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
                    onClick = { onEditTransaction(tx.id) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthYearSelectors(
    month: YearMonth,
    onSelectMonth: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    var monthExpanded by remember { mutableStateOf(false) }
    var yearExpanded by remember { mutableStateOf(false) }
    val currentYear = YearMonth.now().year
    val years = remember(currentYear) { ((currentYear - 6)..(currentYear + 1)).toList().reversed() }
    val locale = Locale.getDefault()
    val months = remember(locale) {
        (1..12).map { m ->
            m to YearMonth.of(2000, m).format(DateTimeFormatter.ofPattern("MMMM", locale))
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        }
    }
    val monthLabel = remember(month.monthValue, locale) {
        YearMonth.of(2000, month.monthValue).format(DateTimeFormatter.ofPattern("MMMM", locale))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ExposedDropdownMenuBox(
            expanded = monthExpanded,
            onExpandedChange = { monthExpanded = !monthExpanded },
            modifier = Modifier.weight(1f),
        ) {
            OutlinedTextField(
                value = monthLabel,
                onValueChange = {},
                readOnly = true,
                label = { Text("Month") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = monthExpanded, onDismissRequest = { monthExpanded = false }) {
                months.forEach { (value, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            monthExpanded = false
                            onSelectMonth(YearMonth.of(month.year, value))
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }

        ExposedDropdownMenuBox(
            expanded = yearExpanded,
            onExpandedChange = { yearExpanded = !yearExpanded },
            modifier = Modifier.weight(1f),
        ) {
            OutlinedTextField(
                value = month.year.toString(),
                onValueChange = {},
                readOnly = true,
                label = { Text("Year") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearExpanded) },
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = yearExpanded, onDismissRequest = { yearExpanded = false }) {
                years.forEach { year ->
                    DropdownMenuItem(
                        text = { Text(year.toString()) },
                        onClick = {
                            yearExpanded = false
                            onSelectMonth(YearMonth.of(year, month.monthValue))
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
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
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Balances", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Current balances across your accounts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BalanceRow(Icons.Default.Wallet, "Cash in hand", Money.format(cashBalanceMinor))
            HorizontalDivider()
            BalanceRow(Icons.Default.AccountBalance, "Bank account", Money.format(bankBalanceMinor))
            if (otherBalances.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    "Other accounts",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
    onClick: () -> Unit,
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
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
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
