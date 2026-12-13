package com.geonwoo.budget.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.uncategorized
import com.geonwoo.budget.domain.model.CategoryNameLocalizer
import com.geonwoo.budget.ui.util.asString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import com.geonwoo.budget.data.local.dao.CategoryTotal
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.ui.component.CategoryIcon
import com.geonwoo.budget.ui.component.LedgerScopeBar
import com.geonwoo.budget.ui.component.MonthTopBar
import com.geonwoo.budget.ui.component.YearMonthPickerDialog
import com.geonwoo.budget.ui.theme.Expense
import com.geonwoo.budget.ui.theme.Income
import com.geonwoo.budget.util.formatDecimal1
import com.geonwoo.budget.util.formatMd
import com.geonwoo.budget.util.formatMoney
import kotlin.math.abs

@Composable
fun StatsScreen(
    vm: StatsViewModel = koinViewModel(),
) {
    val s by vm.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            MonthTopBar(
                yearMonth = s.yearMonth,
                onPrev = { vm.onAction(StatsAction.PrevMonth) },
                onNext = { vm.onAction(StatsAction.NextMonth) },
                onClickMonth = { showDatePicker = true },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LedgerScopeBar(
                selected = s.ledgerFilter,
                onSelect = { vm.onAction(StatsAction.SetLedgerFilter(it)) },
                showLiving = s.showLivingTab,
            )
            Spacer(modifier = Modifier.height(6.dp))
            StatsTabBar(tab = s.tab, onChange = { vm.onAction(StatsAction.SetTab(it)) })
            Spacer(modifier = Modifier.height(10.dp))
            if (s.tab == StatsTab.ASSET) {
                AssetStatsList(
                    state = s,
                    onChangePeriod = { vm.onAction(StatsAction.SetAssetPeriod(it)) },
                )
            } else {
                val txType = if (s.tab == StatsTab.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    item(key = "donut") {
                        DonutChart(items = s.totals, total = s.total, type = txType)
                    }
                    if (s.prevMonthTotal > 0L || s.total > 0L) {
                        item(key = "mom_delta") {
                            MonthDeltaBadge(
                                current = s.total,
                                previous = s.prevMonthTotal,
                                type = txType,
                            )
                        }
                    }
                    if (s.tab == StatsTab.EXPENSE && (s.noSpendDays > 0 || s.topSpendDayLabel != null)) {
                        item(key = "pattern_insight") {
                            SpendingPatternCard(
                                noSpendDays = s.noSpendDays,
                                topDayLabel = s.topSpendDayLabel?.asString(),
                            )
                        }
                    }
                    if (s.tab == StatsTab.EXPENSE && s.cumulativePacing.isNotEmpty() && (s.monthlyExpense > 0L || s.prevMonthTotal > 0L)) {
                        item(key = "cumulative_pacing") {
                            CumulativePacingCard(
                                points = s.cumulativePacing,
                                compareDay = s.pacingCompareDay,
                                deltaFromPrev = s.pacingDeltaFromPrev,
                            )
                        }
                    }
                    if (s.tab == StatsTab.EXPENSE && s.topExpenses.isNotEmpty()) {
                        item(key = "expense_highlights") {
                            ExpenseHighlightsCard(
                                topExpenses = s.topExpenses,
                                frequentExpenses = s.frequentExpenses,
                            )
                        }
                    }
                    if (s.trend.isNotEmpty()) {
                        item(key = "trend") {
                            SixMonthBarChart(
                                items = s.trend,
                                type = txType,
                            )
                        }
                    }
                    items(
                        count = s.totals.size,
                        key = { idx -> s.totals[idx].categoryId ?: -idx.toLong() },
                    ) { idx ->
                        StatRow(item = s.totals[idx], total = s.total)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        YearMonthPickerDialog(
            initial = s.yearMonth,
            onDismiss = { showDatePicker = false },
            onPick = { vm.onAction(StatsAction.JumpTo(it.atDay(1))) },
        )
    }
}

@Composable
private fun StatsTabBar(
    tab: StatsTab,
    onChange: (StatsTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        StatsTab.entries.forEach { t ->
            val selected = tab == t
            val baseMod = Modifier
                .weight(1f)
                .height(36.dp)
            val shadowMod = if (selected) {
                baseMod.shadow(1.dp, RoundedCornerShape(18.dp))
            } else {
                baseMod
            }
            Box(
                modifier = shadowMod
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent,
                    )
                    .clickable { onChange(t) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = t.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun DonutChart(
    items: List<CategoryTotal>,
    total: Long,
    type: TransactionType,
) {
    val mainColor = if (type == TransactionType.EXPENSE) Expense else Income
    val ringBg = MaterialTheme.colorScheme.primaryContainer

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(180.dp)) {
            val stroke = 28f
            val baseSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2f, stroke / 2f)
            drawArc(
                color = ringBg,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = baseSize,
                style = Stroke(width = stroke),
            )
            if (total > 0) {
                var start = -90f
                items.forEach { item ->
                    val sweep = (item.total.toDouble() / total.toDouble() * 360.0).toFloat()
                    val color = item.colorArgb?.let { Color(it) } ?: mainColor
                    drawArc(
                        color = color,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = baseSize,
                        style = Stroke(width = stroke),
                    )
                    start += sweep
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (type == TransactionType.EXPENSE) "지출" else "수입",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = formatMoney(total),
                color = mainColor,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}

@Composable
private fun StatRow(
    item: CategoryTotal,
    total: Long,
) {
    val color = item.colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.primaryContainer
    val percent = if (total > 0) item.total.toDouble() / total.toDouble() * 100.0 else 0.0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val iconKey = item.iconKey
        if (iconKey != null) {
            CategoryIcon(iconKey = iconKey, color = color, size = 36)
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.categoryName?.let { CategoryNameLocalizer.resolve(it) } ?: stringResource(Res.string.uncategorized),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "${formatDecimal1(percent.toDouble())}%  •  ${item.count}건",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            text = formatMoney(item.total),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}


@Composable
private fun MonthDeltaBadge(
    current: Long,
    previous: Long,
    type: TransactionType,
) {
    val diff = current - previous
    val pct = if (previous > 0L) ((diff * 100.0) / previous).toInt() else null
    val label = buildString {
        append("지난달 대비 ")
        if (diff > 0) append("+")
        append(formatMoney(diff))
        append("원")
        if (pct != null) {
            append(" (")
            if (pct > 0) append("+")
            append(pct)
            append("%)")
        }
    }
    val badgeColor = when {
        diff == 0L -> MaterialTheme.colorScheme.onSurfaceVariant
        type == TransactionType.EXPENSE -> if (diff > 0L) Expense else Income
        else -> if (diff > 0L) Income else Expense
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = badgeColor,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(badgeColor.copy(alpha = 0.10f))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun SixMonthBarChart(
    items: List<MonthlyTrendPoint>,
    type: TransactionType,
) {
    val values = items.map { if (type == TransactionType.INCOME) it.income else it.expense }
    val maxVal = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val barColor = if (type == TransactionType.INCOME) Income else Expense
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "최근 6개월 ${if (type == TransactionType.INCOME) "수입" else "지출"} 추이",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            items.forEachIndexed { idx, point ->
                val value = values[idx]
                val fraction = (value.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                val isLast = idx == items.lastIndex
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height((68f * fraction).dp)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(if (isLast) barColor else barColor.copy(alpha = 0.35f)),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${point.yearMonth.monthNumber}월",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                        color = if (isLast) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}


@Composable
private fun AssetStatsList(
    state: StatsUiState,
    onChangePeriod: (Int) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "asset_chart") {
            InteractiveAssetTrendCard(
                items = state.assetTrend,
                netWorth = state.netWorth,
                periodMonths = state.assetPeriodMonths,
                onChangePeriod = onChangePeriod,
            )
        }
        item(key = "asset_mix") {
            AssetCompositionCard(
                cashAndBank = state.cashAndBankTotal,
                savingsAndInvest = state.savingsAndInvestTotal,
                cardDebt = state.cardDebtTotal,
            )
        }
        if (state.accountChanges.isNotEmpty()) {
            item(key = "acc_header") {
                Text(
                    text = "계좌별 당월 증감",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                )
            }
            items(
                count = state.accountChanges.size,
                key = { state.accountChanges[it].account.id },
            ) { idx ->
                AccountChangeItem(row = state.accountChanges[idx])
            }
        }
    }
}

@Composable
private fun InteractiveAssetTrendCard(
    items: List<MonthlyBalance>,
    netWorth: Long,
    periodMonths: Int,
    onChangePeriod: (Int) -> Unit,
) {
    if (items.isEmpty()) return
    var selectedIdx by remember(items) { mutableIntStateOf(items.lastIndex) }
    val selectedItem = items.getOrElse(selectedIdx) { items.last() }
    val prevItem = items.getOrNull(selectedIdx - 1)
    val delta = prevItem?.let { selectedItem.balance - it.balance }

    val chartShape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(chartShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), chartShape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "${selectedItem.yearMonth.formatYm()} 순자산",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${formatMoney(selectedItem.balance)}원",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (delta != null) {
                    Text(
                        text = "전월 대비 ${if (delta >= 0) "+" else ""}${formatMoney(delta)}원",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (delta >= 0) Income else Expense,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(6, 12).forEach { months ->
                    FilterChip(
                        selected = periodMonths == months,
                        onClick = { onChangePeriod(months) },
                        label = { Text(if (months == 6) "6개월" else "1년") },
                    )
                }
            }
        }

        val lineColor = MaterialTheme.colorScheme.primary
        val fillTop = lineColor.copy(alpha = 0.25f)
        val fillBottom = lineColor.copy(alpha = 0.0f)
        val gridColor = MaterialTheme.colorScheme.outlineVariant

        val maxVal = items.maxOf { it.balance }
        val minVal = items.minOf { it.balance }
        val span = (maxVal - minVal).coerceAtLeast(1L)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(items) {
                    detectTapGestures { offset ->
                        if (items.size > 1) {
                            val step = size.width.toFloat() / (items.size - 1)
                            val idx = ((offset.x + step / 2f) / step).toInt().coerceIn(0, items.lastIndex)
                            selectedIdx = idx
                        }
                    }
                },
        ) {
            val padX = 10.dp.toPx()
            val padY = 14.dp.toPx()
            val chartW = (size.width - padX * 2).coerceAtLeast(1f)
            val chartH = (size.height - padY * 2).coerceAtLeast(1f)

            drawLine(
                color = gridColor,
                start = Offset(padX, padY + chartH),
                end = Offset(padX + chartW, padY + chartH),
                strokeWidth = 1.dp.toPx(),
            )

            val points = items.mapIndexed { idx, mb ->
                val x = if (items.size == 1) padX + chartW / 2f else padX + (chartW * idx / (items.size - 1))
                val norm = (mb.balance - minVal).toFloat() / span.toFloat()
                val y = padY + chartH * (1f - norm)
                Offset(x, y)
            }

            if (points.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(points.first().x, padY + chartH)
                    points.forEach { lineTo(it.x, it.y) }
                    lineTo(points.last().x, padY + chartH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(fillTop, fillBottom)),
                )

                val strokePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            points.forEachIndexed { idx, pt ->
                val isSel = idx == selectedIdx
                drawCircle(
                    color = if (isSel) lineColor else lineColor.copy(alpha = 0.6f),
                    radius = if (isSel) 5.dp.toPx() else 3.dp.toPx(),
                    center = pt,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            items.forEachIndexed { idx, mb ->
                if (items.size <= 6 || idx % 2 == 0 || idx == items.lastIndex) {
                    Text(
                        text = "${mb.yearMonth.monthNumber}월",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == selectedIdx) FontWeight.Bold else FontWeight.Normal,
                        color = if (idx == selectedIdx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AssetCompositionCard(
    cashAndBank: Long,
    savingsAndInvest: Long,
    cardDebt: Long,
) {
    val totalPositive = (cashAndBank.coerceAtLeast(0L) + savingsAndInvest.coerceAtLeast(0L)).coerceAtLeast(1L)
    val cashRatio = (cashAndBank.coerceAtLeast(0L).toFloat() / totalPositive).coerceIn(0f, 1f)
    val savRatio = (savingsAndInvest.coerceAtLeast(0L).toFloat() / totalPositive).coerceIn(0f, 1f)

    val compShape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(compShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), compShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "자산 구성",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            if (cashRatio > 0f) {
                Box(
                    modifier = Modifier
                        .weight(cashRatio.coerceAtLeast(0.01f))
                        .height(10.dp)
                        .background(Income),
                )
            }
            if (savRatio > 0f) {
                Box(
                    modifier = Modifier
                        .weight(savRatio.coerceAtLeast(0.01f))
                        .height(10.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("현금·통장", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${formatMoney(cashAndBank)}원", style = MaterialTheme.typography.titleSmall, color = Income, fontWeight = FontWeight.SemiBold)
            }
            Column {
                Text("적금·투자", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${formatMoney(savingsAndInvest)}원", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("카드 미결제", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${formatMoney(cardDebt)}원", style = MaterialTheme.typography.titleSmall, color = Expense, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun AccountChangeItem(row: AccountChangeRow) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIcon(
            iconKey = row.account.iconKey,
            color = Color(row.account.colorArgb),
            size = 36,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(row.account.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "잔액 ${formatMoney(row.balance)}원",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val delta = row.monthDelta
        Text(
            text = (if (delta >= 0) "+" else "") + formatMoney(delta) + "원",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (delta >= 0) Income else Expense,
        )
    }
}


@Composable
private fun CumulativePacingCard(
    points: List<DailyCumulativePoint>,
    compareDay: Int,
    deltaFromPrev: Long,
) {
    val shape = RoundedCornerShape(18.dp)
    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.currentCumulative ?: 0L, it.previousCumulative) }
            ?.coerceAtLeast(1L) ?: 1L
    }
    val lineColor = MaterialTheme.colorScheme.primary
    val prevColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "누적 지출 페이싱",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(lineColor),
                    )
                    Text(
                        text = "이번 달",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(prevColor),
                    )
                    Text(
                        text = "지난 달",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (compareDay > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            val isLess = deltaFromPrev <= 0L
            val summaryText = when {
                deltaFromPrev < 0L -> "${compareDay}일 기준 지난달보다 ${formatMoney(abs(deltaFromPrev))}원 덜 쓰는 중"
                deltaFromPrev > 0L -> "${compareDay}일 기준 지난달보다 ${formatMoney(deltaFromPrev)}원 더 쓰는 중"
                else -> "${compareDay}일 기준 지난달과 비슷한 속도"
            }
            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = if (isLess) Income else Expense,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
        ) {
            val w = size.width
            val h = size.height
            val padTop = 8.dp.toPx()
            val padBottom = 8.dp.toPx()
            val chartH = (h - padTop - padBottom).coerceAtLeast(1f)
            val count = points.size.coerceAtLeast(2)

            for (i in 0..2) {
                val y = padTop + chartH * (i / 2f)
                drawLine(
                    color = gridColor.copy(alpha = 0.6f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 0.8.dp.toPx(),
                )
            }

            fun xFor(idx: Int): Float = (idx.toFloat() / (count - 1).toFloat()) * w
            fun yFor(v: Long): Float = padTop + chartH * (1f - (v.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f))

            val prevPath = Path()
            points.forEachIndexed { idx, pt ->
                val x = xFor(idx)
                val y = yFor(pt.previousCumulative)
                if (idx == 0) prevPath.moveTo(x, y) else prevPath.lineTo(x, y)
            }
            drawPath(
                path = prevPath,
                color = prevColor,
                style = Stroke(
                    width = 1.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                ),
            )

            val activePoints = points.mapIndexedNotNull { idx, pt ->
                pt.currentCumulative?.let { idx to it }
            }
            if (activePoints.isNotEmpty()) {
                val curPath = Path()
                val fillPath = Path()
                activePoints.forEachIndexed { i, (idx, v) ->
                    val x = xFor(idx)
                    val y = yFor(v)
                    if (i == 0) {
                        curPath.moveTo(x, y)
                        fillPath.moveTo(x, padTop + chartH)
                        fillPath.lineTo(x, y)
                    } else {
                        curPath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                val lastIdx = activePoints.last().first
                val lastVal = activePoints.last().second
                fillPath.lineTo(xFor(lastIdx), padTop + chartH)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
                        startY = padTop,
                        endY = padTop + chartH,
                    ),
                )
                drawPath(
                    path = curPath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                val lastOffset = Offset(xFor(lastIdx), yFor(lastVal))
                drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = lastOffset)
                drawCircle(color = lineColor, radius = 3.dp.toPx(), center = lastOffset)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "1일",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${points.size / 2}일",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${points.size}일",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExpenseHighlightsCard(
    topExpenses: List<TopExpenseItem>,
    frequentExpenses: List<FrequentExpenseItem>,
) {
    var mode by remember { mutableIntStateOf(0) }
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "지출 하이라이트",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                listOf("큰 지출", "자주 쓴 내역").forEachIndexed { idx, label ->
                    val selected = mode == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent,
                            )
                            .clickable { mode = idx }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (mode == 0) {
            topExpenses.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(20.dp),
                    )
                    CategoryIcon(
                        iconKey = item.iconKey ?: "etc",
                        color = Color(item.colorArgb),
                        size = 32,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${item.date.formatMd()} · ${item.categoryName.ifEmpty { stringResource(Res.string.uncategorized) }.let { CategoryNameLocalizer.resolve(it) }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "${formatMoney(item.amount)}원",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (idx < topExpenses.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
            }
        } else {
            if (frequentExpenses.isEmpty()) {
                Text(
                    text = "2회 이상 반복된 지출 내역이 아직 없어요",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                frequentExpenses.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(20.dp),
                        )
                        CategoryIcon(
                            iconKey = item.iconKey ?: "etc",
                            color = Color(item.colorArgb),
                            size = 32,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${item.count}회 지출",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Text(
                            text = "${formatMoney(item.totalAmount)}원",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (idx < frequentExpenses.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpendingPatternCard(
    noSpendDays: Int,
    topDayLabel: String?,
) {
    val patShape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(patShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), patShape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "무지출 데이 ${noSpendDays}일",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Income,
        )
        if (topDayLabel != null) {
            Text(
                text = topDayLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
