package com.expensetracker.app.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expensetracker.app.domain.model.Money
import com.expensetracker.app.domain.model.MonthlyTrendPoint
import com.expensetracker.app.domain.model.TransactionType
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    state: InsightsUiState,
    onBack: () -> Unit,
    onRangeChange: (Int?) -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
) {
    var tab by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Insights", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RangeChips(state.rangeMonths, state.trend.size, onRangeChange)
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Trends") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Categories") })
            }
            when (tab) {
                0 -> TrendsTab(state, onSelectMonth)
                1 -> CategoriesTab(state)
            }
            Spacer(Modifier.height(72.dp))
        }
    }
}

@Composable
private fun RangeChips(selected: Int?, monthCount: Int, onRangeChange: (Int?) -> Unit) {
    Text(
        if (selected == null) "All time · $monthCount months" else "Last $selected months",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf<Int?>(3, 6, 12, null).forEach { months ->
            FilterChip(
                selected = selected == months,
                onClick = { onRangeChange(months) },
                label = { Text(if (months == null) "All" else "${months}M") },
            )
        }
    }
}

@Composable
private fun TrendsTab(state: InsightsUiState, onSelectMonth: (YearMonth) -> Unit) {
    SummaryCard(state)
    TrendLineCard(state, onSelectMonth)
    MonthlyBarsCard(state, onSelectMonth)
    QuickFactsCard(state)
}

@Composable
private fun CategoriesTab(state: InsightsUiState) {
    CategoryBreakdownCard(state)
    CategoryTotalsCard(state)
}

@Composable
private fun SummaryCard(state: InsightsUiState) {
    InsightCard {
        Text("Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            monthFullLabel(state.selectedMonth),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryStat("Total spent", Money.format(state.totalExpenseMinor), MaterialTheme.colorScheme.error, Modifier.weight(1f))
            SummaryStat("Total income", Money.format(state.totalIncomeMinor), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            SummaryStat("Net", Money.format(state.netMinor), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryStat("Avg / month", Money.format(state.averageExpenseMinor), MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
            SummaryStat(
                "Savings rate",
                state.savingsRatePercent?.let { "$it%" } ?: "—",
                MaterialTheme.colorScheme.tertiary,
                Modifier.weight(1f),
            )
            SummaryStat(
                "Transactions",
                state.selectedTransactions.size.toString(),
                MaterialTheme.colorScheme.onSurfaceVariant,
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TrendLineCard(state: InsightsUiState, onSelectMonth: (YearMonth) -> Unit) {
    val points = state.trend
    if (points.isEmpty()) return
    var showSpend by remember { mutableStateOf(true) }
    var showIncome by remember { mutableStateOf(true) }
    val selectedIndex = points.indexOfFirst { it.month == state.selectedMonth }.coerceAtLeast(0)
    val selected = points[selectedIndex]
    val spendColor = MaterialTheme.colorScheme.error
    val incomeColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow

    InsightCard {
        Text("Income & spending trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Tap or drag across the chart to inspect a month", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = showSpend,
                onClick = { if (showIncome || !showSpend) showSpend = !showSpend },
                label = { Text("Spent") },
                leadingIcon = { Box(Modifier.size(8.dp).clip(CircleShape).background(spendColor)) },
            )
            FilterChip(
                selected = showIncome,
                onClick = { if (showSpend || !showIncome) showIncome = !showIncome },
                label = { Text("Income") },
                leadingIcon = { Box(Modifier.size(8.dp).clip(CircleShape).background(incomeColor)) },
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LineStat("Selected month", monthFullLabel(selected.month), null, Modifier.weight(1.4f))
            LineStat("Spent", Money.format(selected.expenseMinor), spendColor, Modifier.weight(1f))
            LineStat("Income", Money.format(selected.incomeMinor), incomeColor, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(200.dp)) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val index = nearestIndex(offset.x, size.width.toFloat(), points.size)
                            onSelectMonth(points[index].month)
                        }
                    }
                    .pointerInput(points) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val index = nearestIndex(offset.x, size.width.toFloat(), points.size)
                                onSelectMonth(points[index].month)
                            },
                            onHorizontalDrag = { change, _ ->
                                val index = nearestIndex(change.position.x, size.width.toFloat(), points.size)
                                onSelectMonth(points[index].month)
                            },
                        )
                    }
            ) {
                drawLineChart(
                    points = points,
                    selectedIndex = selectedIndex,
                    showSpend = showSpend,
                    showIncome = showIncome,
                    spendColor = spendColor,
                    incomeColor = incomeColor,
                    gridColor = gridColor,
                    surfaceColor = surfaceColor,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            points.forEachIndexed { index, point ->
                Text(
                    monthShortLabel(point.month),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (index == selectedIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectMonth(point.month) },
                )
            }
        }
    }
}

@Composable
private fun MonthlyBarsCard(state: InsightsUiState, onSelectMonth: (YearMonth) -> Unit) {
    val points = state.trend
    if (points.isEmpty()) return
    val maxValue = maxOf(1L, points.maxOf { it.expenseMinor }, points.maxOf { it.incomeMinor })
    val spendColor = MaterialTheme.colorScheme.error
    val incomeColor = MaterialTheme.colorScheme.primary

    InsightCard {
        Text("Month-by-month comparison", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LegendDot("Spent", spendColor)
            LegendDot("Income", incomeColor)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            points.forEach { point ->
                val isSelected = point.month == state.selectedMonth
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { onSelectMonth(point.month) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Row(
                        Modifier.height(96.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Bar(
                            fraction = point.expenseMinor.toFloat() / maxValue.toFloat(),
                            color = spendColor,
                            dimmed = !isSelected,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(3.dp))
                        Bar(
                            fraction = point.incomeMinor.toFloat() / maxValue.toFloat(),
                            color = incomeColor,
                            dimmed = !isSelected,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        monthShortLabel(point.month),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickFactsCard(state: InsightsUiState) {
    InsightCard {
        Text("Quick facts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(monthFullLabel(state.selectedMonth), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        val largest = state.largestExpense
        FactRow("Largest expense", if (largest == null) "—" else Money.format(largest.amountMinor))
        FactRow("Spending days", state.spendingDays.toString())
        FactRow("Average per spending day", Money.format(state.averageSpendPerDay))
        FactRow("Transactions this month", state.selectedTransactions.size.toString())
    }
}

@Composable
private fun CategoryBreakdownCard(state: InsightsUiState) {
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    val shares = state.categoryShares(type)
    val total = if (type == TransactionType.EXPENSE) state.selectedPoint?.expenseMinor ?: 0L else state.selectedPoint?.incomeMinor ?: 0L

    InsightCard {
        Text("Category breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(monthFullLabel(state.selectedMonth), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = type == TransactionType.EXPENSE, onClick = { type = TransactionType.EXPENSE }, label = { Text("Spent") })
            FilterChip(selected = type == TransactionType.INCOME, onClick = { type = TransactionType.INCOME }, label = { Text("Income") })
        }
        Spacer(Modifier.height(10.dp))
        if (shares.isEmpty()) {
            Text("No ${if (type == TransactionType.EXPENSE) "spending" else "income"} recorded this month.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            shares.forEach { share ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(share.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${share.percent}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        Text(Money.format(share.totalMinor), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(
                            Modifier
                                .fillMaxWidth(share.percent / 100f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (type == TransactionType.EXPENSE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary),
                        )
                    }
                    Text("${share.count} ${if (share.count == 1) "entry" else "entries"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(6.dp))
            }
            HorizontalDivider()
            Text("Total: ${Money.format(total)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CategoryTotalsCard(state: InsightsUiState) {
    val shares = rangeCategoryShares(state)
    InsightCard {
        Text("Top categories in range", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Across all months in the selected range", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        if (shares.isEmpty()) {
            Text("No spending recorded in this range.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            shares.take(8).forEach { share ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(share.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${share.percent}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text(Money.format(share.totalMinor), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun InsightCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun SummaryStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

@Composable
private fun LineStat(label: String, value: String, color: Color? = null, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = color ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FactRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Bar(fraction: Float, color: Color, dimmed: Boolean, modifier: Modifier = Modifier) {
    val height = (max(0.03f, fraction.coerceIn(0f, 1f)) * 96f).dp
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .background(if (dimmed) color.copy(alpha = 0.35f) else color),
    )
}

private fun rangeCategoryShares(state: InsightsUiState): List<CategoryShare> {
    val months = state.trend.map { it.month }.toSet()
    val items = state.transactions.filter {
        it.type == TransactionType.EXPENSE && YearMonth.from(it.occurredAt) in months
    }
    if (items.isEmpty()) return emptyList()
    val total = items.sumOf { it.amountMinor }.coerceAtLeast(1L)
    return items
        .groupBy { it.categoryId }
        .map { (id, txs) ->
            val amount = txs.sumOf { it.amountMinor }
            CategoryShare(
                name = id?.let { categoryId -> state.categories.firstOrNull { it.id == categoryId }?.name } ?: "Uncategorized",
                totalMinor = amount,
                count = txs.size,
                percent = ((amount * 100) / total).toInt().coerceIn(0, 100),
            )
        }
        .sortedByDescending { it.totalMinor }
}

private fun nearestIndex(x: Float, width: Float, count: Int): Int {
    if (count <= 1) return 0
    val pad = 10.dp.value * 3f
    val plotWidth = (width - pad * 2).coerceAtLeast(1f)
    val fraction = ((x - pad) / plotWidth).coerceIn(0f, 1f)
    return (fraction * (count - 1)).toInt().coerceIn(0, count - 1)
}

private fun DrawScope.drawLineChart(
    points: List<MonthlyTrendPoint>,
    selectedIndex: Int,
    showSpend: Boolean,
    showIncome: Boolean,
    spendColor: Color,
    incomeColor: Color,
    gridColor: Color,
    surfaceColor: Color,
) {
    val padLeft = 10.dp.toPx()
    val padRight = 10.dp.toPx()
    val padTop = 14.dp.toPx()
    val padBottom = 10.dp.toPx()
    val plotWidth = (size.width - padLeft - padRight).coerceAtLeast(1f)
    val plotHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)
    val baseline = padTop + plotHeight
    val maxValue = maxOf(1L, points.maxOf { it.expenseMinor }, points.maxOf { it.incomeMinor }).toFloat() * 1.15f

    val xAt: (Int) -> Float = { index ->
        if (points.size == 1) padLeft + plotWidth / 2f
        else padLeft + plotWidth * (index.toFloat() / (points.size - 1))
    }
    val yAt: (Long) -> Float = { value -> padTop + plotHeight * (1f - value.toFloat() / maxValue) }

    for (i in 0..4) {
        val y = padTop + plotHeight * (i / 4f)
        drawLine(gridColor, Offset(padLeft, y), Offset(size.width - padRight, y), 1.dp.toPx())
    }

    val spendPoints = points.mapIndexed { index, point -> Offset(xAt(index), yAt(point.expenseMinor)) }
    val incomePoints = points.mapIndexed { index, point -> Offset(xAt(index), yAt(point.incomeMinor)) }
    if (showSpend) drawSeries(spendPoints, spendColor, baseline)
    if (showIncome) drawSeries(incomePoints, incomeColor, baseline)

    val selectedX = xAt(selectedIndex)
    drawLine(
        color = gridColor,
        start = Offset(selectedX, padTop),
        end = Offset(selectedX, baseline),
        strokeWidth = 1.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f),
    )

    fun drawDots(series: List<Offset>, color: Color) {
        series.forEachIndexed { index, offset ->
            val selected = index == selectedIndex
            drawCircle(surfaceColor, if (selected) 7.dp.toPx() else 5.dp.toPx(), offset)
            drawCircle(color, if (selected) 5.dp.toPx() else 3.dp.toPx(), offset)
        }
    }
    if (showSpend) drawDots(spendPoints, spendColor)
    if (showIncome) drawDots(incomePoints, incomeColor)
}

private fun DrawScope.drawSeries(points: List<Offset>, color: Color, baseline: Float) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        drawCircle(color, 5.dp.toPx(), points.first())
        return
    }
    val linePath = smoothPath(points)
    val fillPath = Path().apply {
        addPath(linePath)
        lineTo(points.last().x, baseline)
        lineTo(points.first().x, baseline)
        close()
    }
    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(color.copy(alpha = 0.22f), Color.Transparent),
            startY = points.minOf { it.y },
            endY = baseline,
        ),
    )
    drawPath(linePath, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
}

private fun smoothPath(points: List<Offset>): Path {
    val path = Path()
    path.moveTo(points.first().x, points.first().y)
    for (i in 0 until points.size - 1) {
        val p0 = points.getOrNull(i - 1) ?: points[i]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points.getOrNull(i + 2) ?: p2
        path.cubicTo(
            p1.x + (p2.x - p0.x) / 6f,
            p1.y + (p2.y - p0.y) / 6f,
            p2.x - (p3.x - p1.x) / 6f,
            p2.y - (p3.y - p1.y) / 6f,
            p2.x,
            p2.y,
        )
    }
    return path
}

private fun monthShortLabel(month: YearMonth): String {
    val locale = Locale.getDefault()
    return month.format(DateTimeFormatter.ofPattern("MMM", locale))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
}

private fun monthFullLabel(month: YearMonth): String {
    val locale = Locale.getDefault()
    return month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
}
