package com.geonwoo.budget.ui.calendar

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import com.geonwoo.budget.ui.util.resolveString
import org.orbitmvi.orbit.compose.collectSideEffect
import com.geonwoo.budget.data.repository.AccountWithBalance
import com.geonwoo.budget.ui.component.DailyTransactionCard
import com.geonwoo.budget.ui.component.LedgerScopeBar
import com.geonwoo.budget.ui.component.MonthJumpDialog
import com.geonwoo.budget.ui.component.MonthSummaryCard
import com.geonwoo.budget.ui.component.MonthTopBar
import com.geonwoo.budget.ui.component.groupByDay
import com.geonwoo.budget.ui.theme.Expense
import com.geonwoo.budget.ui.theme.Income
import com.geonwoo.budget.util.dayOfWeekShortKo
import com.geonwoo.budget.util.formatDecimal0
import com.geonwoo.budget.util.formatDecimal1
import com.geonwoo.budget.util.formatMd
import com.geonwoo.budget.util.formatMoney
import kotlinx.coroutines.flow.distinctUntilChanged
import com.geonwoo.budget.util.YearMonth
import com.geonwoo.budget.util.todayNow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlin.math.abs

private const val PAGER_INITIAL = 5000
private const val PAGER_COUNT = 10001

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onClickTx: (Long) -> Unit,
    onAdd: (LocalDate) -> Unit,
    onSearch: () -> Unit = {},
    vm: CalendarViewModel = koinViewModel(),
) {
    val s by vm.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }
    var showReconcileSheet by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val baseMonth = remember { YearMonth.now() }

    vm.collectSideEffect { event ->
        when (event) {
            is CalendarEvent.ShowMessage -> snackbar.showSnackbar(event.message.resolveString())
        }
    }

    fun pageToMonth(page: Int): YearMonth = baseMonth.plusMonths((page - PAGER_INITIAL).toLong())
    fun monthToPage(ym: YearMonth): Int =
        (ym.year - baseMonth.year) * 12 + (ym.monthNumber - baseMonth.monthNumber) + PAGER_INITIAL

    val pagerState = rememberPagerState(
        initialPage = monthToPage(s.yearMonth),
        pageCount = { PAGER_COUNT },
    )

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val newMonth = pageToMonth(page)
                if (newMonth != s.yearMonth) {
                    vm.onAction(CalendarAction.GoToMonth(newMonth))
                }
            }
    }

    LaunchedEffect(s.yearMonth) {
        val target = monthToPage(s.yearMonth)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            MonthTopBar(
                yearMonth = s.yearMonth,
                onPrev = { vm.onAction(CalendarAction.PrevMonth) },
                onNext = { vm.onAction(CalendarAction.NextMonth) },
                onClickMonth = { showDatePicker = true },
                leading = {
                    val verifiedDate = s.lastVerifiedDate
                    val isVerified = verifiedDate != null && s.selectedDate <= verifiedDate
                    Surface(
                        onClick = { showReconcileSheet = true },
                        shape = CircleShape,
                        color = if (isVerified) {
                            Income.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (isVerified) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                                contentDescription = "잔액 확인",
                                tint = if (isVerified) Income else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (isVerified) "확인됨" else "잔액확인",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isVerified) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isVerified) Income else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { vm.onAction(CalendarAction.JumpTo(todayNow())) }) {
                        Icon(Icons.Filled.Today, contentDescription = "오늘")
                    }
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Filled.Search, contentDescription = "검색")
                    }
                },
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
                onSelect = { vm.onAction(CalendarAction.SetLedgerFilter(it)) },
                showLiving = s.showLivingTab,
            )
            Spacer(modifier = Modifier.height(4.dp))
            MonthSummaryCard(s.totalIncome, s.totalExpense)
            Spacer(modifier = Modifier.height(8.dp))
            WeekHeader()
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                verticalAlignment = Alignment.Top,
            ) { page ->
                val pageMonth = pageToMonth(page)
                val isCurrent = pageMonth == s.yearMonth
                val cells = if (isCurrent) s.cells else emptyMap()
                val selectedDate = if (isCurrent) s.selectedDate else pageMonth.atDay(1)
                CalendarGrid(
                    yearMonth = pageMonth,
                    cells = cells,
                    selected = selectedDate,
                    lastVerifiedDate = s.lastVerifiedDate,
                    onSelect = { vm.onAction(CalendarAction.SelectDate(it)) },
                )
            }
            val groups = remember(s.selectedItems) { groupByDay(s.selectedItems) }
            val dayIncome = groups.sumOf { it.income }
            val dayExpense = groups.sumOf { it.expense }
            Spacer(modifier = Modifier.height(4.dp))
            SelectedDayHeader(
                date = s.selectedDate,
                income = dayIncome,
                expense = dayExpense,
                onAdd = { onAdd(s.selectedDate) },
            )
            if (groups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 20.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Text(
                        text = "이 날 거래가 없어요",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    groups.forEach { group ->
                        item(key = "c_${group.date}") {
                            DailyTransactionCard(items = group.items, onClick = onClickTx)
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        MonthJumpDialog(
            initialDate = s.selectedDate,
            onDismiss = { showDatePicker = false },
            onJump = { vm.onAction(CalendarAction.JumpTo(it)) },
        )
    }

    if (showReconcileSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showReconcileSheet = false },
            sheetState = sheetState,
        ) {
            ReconcileSheet(
                date = s.selectedDate,
                totalBalance = s.balanceAtSelectedDate,
                accounts = s.accountBalancesAtSelectedDate,
                onConfirmMatch = {
                    vm.onAction(CalendarAction.MarkVerified(s.selectedDate))
                    showReconcileSheet = false
                },
                onAdjustAccount = { accountId, actualBalance ->
                    vm.onAction(CalendarAction.ReconcileWithActual(accountId, actualBalance, s.selectedDate))
                    showReconcileSheet = false
                },
            )
        }
    }
}

@Composable
private fun WeekHeader() {
    val days = listOf("일", "월", "화", "수", "목", "금", "토")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        days.forEachIndexed { index, label ->
            val color = when (index) {
                0 -> Expense
                6 -> Income
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = color,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun CalendarGrid(
    yearMonth: YearMonth,
    cells: Map<LocalDate, DayCellSummary>,
    selected: LocalDate,
    lastVerifiedDate: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstDay = yearMonth.atDay(1)
    val leading = firstDay.dayOfWeek.isoDayNumber % 7
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalSlots = leading + daysInMonth
    val rows = (totalSlots + 6) / 7
    val today = todayNow()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    ) {
        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val day = row * 7 + col - leading + 1
                    val cellModifier = Modifier
                        .weight(1f)
                        .aspectRatio(0.78f)
                        .padding(2.dp)
                    if (day in 1..daysInMonth) {
                        val date = yearMonth.atDay(day)
                        DayCell(
                            date = date,
                            cell = cells[date],
                            isToday = date == today,
                            isSelected = date == selected,
                            isVerified = date == lastVerifiedDate,
                            isSunday = col == 0,
                            isSaturday = col == 6,
                            onClick = { onSelect(date) },
                            modifier = cellModifier,
                        )
                    } else {
                        Box(modifier = cellModifier)
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    cell: DayCellSummary?,
    isToday: Boolean,
    isSelected: Boolean,
    isVerified: Boolean,
    isSunday: Boolean,
    isSaturday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val border = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val bg = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .border(
                width = if (isSelected) 0.8.dp else 0.dp,
                color = border,
                shape = MaterialTheme.shapes.small,
            )
            .background(bg)
            .clickable(onClick = onClick)
            .padding(2.dp),
    ) {
        if (isVerified) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(Income),
            )
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        val dayColor = when {
            isSunday -> Expense
            isSaturday -> Income
            else -> MaterialTheme.colorScheme.onSurface
        }
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .clip(CircleShape)
                .background(if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent)
                .padding(
                    horizontal = if (isToday) 6.dp else 0.dp,
                    vertical = if (isToday) 1.dp else 0.dp,
                ),
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                color = if (isToday) Color.White else dayColor,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            )
        }
        if (cell != null) {
            if (cell.income > 0) {
                Text(
                    text = compact(cell.income),
                    color = Income,
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                )
            }
            if (cell.expense > 0) {
                Text(
                    text = compact(cell.expense),
                    color = Expense,
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                )
            }
        }
        }
    }
}

private fun compact(v: Long): String {
    val abs = abs(v)
    return when {
        abs >= 100_000_000 -> "${formatDecimal1(v / 1.0e8)}억"
        abs >= 10_000 -> "${formatDecimal0(v / 10_000.0)}만"
        abs >= 1_000 -> "${formatDecimal1(v / 1_000.0)}천"
        else -> formatMoney(v)
    }
}


@Composable
private fun SelectedDayHeader(
    date: LocalDate,
    income: Long,
    expense: Long,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = date.formatMd(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = date.dayOfWeekShortKo(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.weight(1f))
        if (income > 0) {
            Text(
                text = "+${formatMoney(income)}",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                color = Income,
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        if (expense > 0) {
            Text(
                text = "-${formatMoney(expense)}",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                color = Expense,
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        val btnShape = RoundedCornerShape(10.dp)
        Surface(
            onClick = onAdd,
            shape = btnShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                width = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "거래 추가",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "추가",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun BalanceVerifyBar(
    selectedDate: LocalDate,
    balance: Long,
    isVerified: Boolean,
    onOpenVerify: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
            .clickable(onClick = onOpenVerify)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isVerified) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Income,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column {
                Text(
                    text = "${selectedDate.monthNumber}월 ${selectedDate.dayOfMonth}일 기준 잔액",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${formatMoney(balance)}원",
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Text(
            text = if (isVerified) "확인 완료" else "잔액 확인",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isVerified) Income else MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun ReconcileSheet(
    date: LocalDate,
    totalBalance: Long,
    accounts: List<AccountWithBalance>,
    onConfirmMatch: () -> Unit,
    onAdjustAccount: (accountId: Long, actualBalance: Long) -> Unit,
) {
    var selectedAccId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.account?.id) }
    var actualText by remember { mutableStateOf("") }
    var showAdjust by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "${date.monthNumber}월 ${date.dayOfMonth}일 자산 대조",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "가계부상 기준 잔액: ${formatMoney(totalBalance)}원",
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.primary,
        )

        if (accounts.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                accounts.forEach { awb ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(awb.account.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${formatMoney(awb.balance)}원",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        Button(
            onClick = onConfirmMatch,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("실제 잔액과 일치해요 (확인 완료)")
        }

        if (accounts.isNotEmpty()) {
            if (!showAdjust) {
                TextButton(
                    onClick = { showAdjust = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = "끝내 누락 내역을 못 찾겠어요 (차액 직접 보정)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "누락된 거래를 먼저 찾아 입력하는 것을 권장합니다. 정말 찾을 수 없을 때만 최후의 수단으로 보정해 주세요.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    accounts.forEach { awb ->
                        FilterChip(
                            selected = selectedAccId == awb.account.id,
                            onClick = { selectedAccId = awb.account.id },
                            label = { Text(awb.account.name) },
                        )
                    }
                }
                OutlinedTextField(
                    value = actualText,
                    onValueChange = { v -> actualText = v.filter { it.isDigit() || it == '-' } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("실제 통장/현금 잔액 (원)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                val actualVal = actualText.toLongOrNull()
                val accId = selectedAccId
                val selectedBookBalance = accounts.firstOrNull { it.account.id == accId }?.balance
                if (actualVal != null && selectedBookBalance != null) {
                    val diff = actualVal - selectedBookBalance
                    val previewText = when {
                        diff == 0L -> "가계부 잔액과 일치합니다 (추가 내역 없음)"
                        diff > 0L -> "차액 +${formatMoney(diff)}원 → '잔액 보정' 수입 내역이 추가됩니다"
                        else -> "차액 -${formatMoney(-diff)}원 → '잔액 보정' 지출 내역이 추가됩니다"
                    }
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (diff == 0L) Income else Expense,
                    )
                }
                TextButton(
                    onClick = {
                        if (accId != null && actualVal != null) {
                            onAdjustAccount(accId, actualVal)
                        }
                    },
                    enabled = accId != null && actualVal != null,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("차액 보정 내역 추가 후 확인 완료")
                }
            }
        }
    }
}
