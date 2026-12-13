package com.geonwoo.budget.ui.home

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.amount_won
import budget.shared.generated.resources.home_empty
import budget.shared.generated.resources.home_living_pace_daily_detail
import budget.shared.generated.resources.home_living_pace_no_budget
import budget.shared.generated.resources.home_living_pace_over
import budget.shared.generated.resources.home_living_pace_week
import budget.shared.generated.resources.home_search_cd
import budget.shared.generated.resources.tx_add_title
import com.geonwoo.budget.ui.util.asString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import com.geonwoo.budget.domain.state.LedgerFilter
import com.geonwoo.budget.ui.component.AppFab
import com.geonwoo.budget.ui.component.LedgerScopeBar
import com.geonwoo.budget.ui.component.MonthSummaryCard
import com.geonwoo.budget.ui.component.MonthTopBar
import com.geonwoo.budget.ui.component.YearMonthPickerDialog
import com.geonwoo.budget.ui.component.groupByDay
import com.geonwoo.budget.ui.component.transactionDailyList
import com.geonwoo.budget.ui.theme.Expense
import com.geonwoo.budget.ui.theme.Income
import com.geonwoo.budget.util.formatMoney

@Composable
fun HomeScreen(
    onClickTx: (Long) -> Unit,
    onAdd: () -> Unit = {},
    onSearch: () -> Unit = {},
    onOpenAccount: (Long) -> Unit = {},
    vm: HomeViewModel = koinViewModel(),
) {
    val state by vm.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            MonthTopBar(
                yearMonth = state.yearMonth,
                onPrev = { vm.onAction(HomeAction.PrevMonth) },
                onNext = { vm.onAction(HomeAction.NextMonth) },
                onClickMonth = { showDatePicker = true },
                actions = {
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Filled.Search, contentDescription = stringResource(Res.string.home_search_cd))
                    }
                },
            )
        },
        floatingActionButton = {
            AppFab(onClick = onAdd, contentDescription = stringResource(Res.string.tx_add_title))
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            HomeContent(
                state = state,
                onSelectFilter = { vm.onAction(HomeAction.SetLedgerFilter(it)) },
                onClickTx = onClickTx,
                onOpenAccount = onOpenAccount,
            )
        }
    }

    if (showDatePicker) {
        YearMonthPickerDialog(
            initial = state.yearMonth,
            onDismiss = { showDatePicker = false },
            onPick = { vm.onAction(HomeAction.JumpTo(it.atDay(1))) },
        )
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onSelectFilter: (LedgerFilter) -> Unit,
    onClickTx: (Long) -> Unit,
    onOpenAccount: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LedgerScopeBar(
            selected = state.ledgerFilter,
            onSelect = onSelectFilter,
            showLiving = state.showLivingTab,
        )
        Spacer(modifier = Modifier.height(4.dp))
        MonthSummaryCard(state.income, state.expense)
        if (state.reminders.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            ReminderRow(
                reminders = state.reminders,
                onClickAccount = onOpenAccount,
            )
        }
        state.livingPace?.let { pace ->
            Spacer(modifier = Modifier.height(8.dp))
            LivingPaceCard(pace = pace)
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (state.transactions.isEmpty()) {
            EmptyTransactions()
        } else {
            val groups = groupByDay(state.transactions)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp),
            ) {
                transactionDailyList(groups, onClickTx)
            }
        }
    }
}

@Composable
private fun LivingPaceCard(pace: LivingPaceInfo) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.home_living_pace_week),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(Res.string.amount_won, formatMoney(pace.weekSpent)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Expense,
            )
        }
        if (pace.budgetAmount != null && pace.budgetAmount > 0L) {
            val ratio = (pace.monthSpent.toFloat() / pace.budgetAmount.toFloat()).coerceIn(0f, 1f)
            val remaining = pace.budgetAmount - pace.monthSpent
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (remaining < 0L) Expense else Income,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            Text(
                text = if (remaining < 0L) {
                    stringResource(Res.string.home_living_pace_over, formatMoney(-remaining))
                } else {
                    stringResource(
                        Res.string.home_living_pace_daily_detail,
                        pace.remainingDays,
                        formatMoney(pace.dailyRecommended ?: 0L),
                        formatMoney(remaining)
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (remaining < 0L) Expense else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = stringResource(Res.string.home_living_pace_no_budget),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyTransactions() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 64.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Text(
            text = stringResource(Res.string.home_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}


@Composable
private fun ReminderRow(
    reminders: List<UpcomingReminder>,
    onClickAccount: (Long) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        reminders.forEach { item ->
            val dDay = if (item.daysUntil == 0) "D-DAY" else "D-${item.daysUntil}"
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                    .let { mod ->
                        if (item.accountId != null) mod.clickable { onClickAccount(item.accountId) } else mod
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dDay,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(
                        text = item.title.asString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = item.subtitle.asString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
