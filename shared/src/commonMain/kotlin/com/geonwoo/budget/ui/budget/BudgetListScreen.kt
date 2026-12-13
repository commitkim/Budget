package com.geonwoo.budget.ui.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.all
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import com.geonwoo.budget.domain.model.localizedName
import com.geonwoo.budget.ui.util.resolveString
import org.orbitmvi.orbit.compose.collectSideEffect
import com.geonwoo.budget.ui.component.AppFab
import com.geonwoo.budget.ui.component.CategoryIcon
import com.geonwoo.budget.ui.component.LedgerScopeBar
import com.geonwoo.budget.ui.component.MonthSwitcher
import com.geonwoo.budget.ui.theme.Expense
import com.geonwoo.budget.ui.theme.Income
import com.geonwoo.budget.ui.theme.Warning
import com.geonwoo.budget.util.formatMoney
import com.geonwoo.budget.util.todayNow
import com.geonwoo.budget.util.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetListScreen(
    onBack: () -> Unit,
    onAdd: (categoryId: Long?) -> Unit,
    onEdit: (Long) -> Unit,
    vm: BudgetListViewModel = koinViewModel(),
) {
    val s by vm.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    vm.collectSideEffect { event ->
        when (event) {
            is BudgetListEvent.ShowMessage -> snackbar.showSnackbar(event.message.resolveString())
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    MonthSwitcher(
                        yearMonth = s.yearMonth,
                        onPrev = { vm.onAction(BudgetListAction.PrevMonth) },
                        onNext = { vm.onAction(BudgetListAction.NextMonth) },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    IconButton(onClick = { vm.onAction(BudgetListAction.CopyFromPreviousMonth) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "지난달 예산 가져오기")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )
        },
        floatingActionButton = {
            AppFab(onClick = { onAdd(null) }, contentDescription = "예산 추가")
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LedgerScopeBar(
                selected = s.ledgerFilter,
                onSelect = { vm.onAction(BudgetListAction.SetLedgerFilter(it)) },
                showLiving = s.showLivingTab,
            )
            TotalCard(total = s.totalBudget, spent = s.totalSpent, yearMonth = s.yearMonth)
            if (s.rows.isEmpty()) {
                EmptyState(onAdd = { onAdd(null) })
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(
                        count = s.rows.size,
                        key = { idx -> s.rows[idx].budget.id },
                    ) { idx ->
                        val row = s.rows[idx]
                        BudgetRowItem(
                            row = row,
                            onClick = { onEdit(row.budget.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TotalCard(
    total: Long?,
    spent: Long,
    yearMonth: YearMonth,
) {
    val ratio = if (total == null || total <= 0L) {
        0f
    } else {
        (spent.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
    val barColor = when {
        total == null -> MaterialTheme.colorScheme.primary
        spent > total -> Expense
        ratio > 0.8f -> Warning
        else -> Income
    }
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape)
            .padding(20.dp),
    ) {
        Text(
            text = if (total != null) "이번 달 예산" else "월 예산을 설정해 보세요",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (total != null) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formatMoney(spent),
                    color = barColor,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = " / " + formatMoney(total),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            Spacer(modifier = Modifier.height(8.dp))
            val remaining = total - spent
            val paceText = if (remaining < 0L) {
                "예산을 ${formatMoney(-remaining)}원 초과했어요"
            } else if (yearMonth == YearMonth.now()) {
                val today = todayNow()
                val remainingDays = (yearMonth.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
                val daily = remaining / remainingDays
                "남은 ${remainingDays}일 · 하루 권장 ${formatMoney(daily)}원 (잔여 ${formatMoney(remaining)}원)"
            } else {
                "남은 예산 ${formatMoney(remaining)}원"
            }
            Text(
                text = paceText,
                style = MaterialTheme.typography.bodySmall,
                color = if (remaining < 0L) Expense else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = "지출 " + formatMoney(spent),
                color = Expense,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}

@Composable
private fun BudgetRowItem(
    row: BudgetRow,
    onClick: () -> Unit,
) {
    val ratio = if (row.budget.amount > 0L) {
        (row.spent.toFloat() / row.budget.amount.toFloat()).coerceIn(0f, 1.5f)
    } else {
        0f
    }
    val barColor = when {
        row.spent > row.budget.amount -> Expense
        ratio > 0.8f -> Warning
        else -> Income
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (row.category != null) {
            CategoryIcon(
                iconKey = row.category.iconKey,
                color = Color(row.category.colorArgb),
                size = 36,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = row.category?.localizedName() ?: stringResource(Res.string.all),
                style = MaterialTheme.typography.bodyLarge,
            )
            LinearProgressIndicator(
                progress = { ratio.coerceAtMost(1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            Text(
                text = "${formatMoney(row.spent)} / ${formatMoney(row.budget.amount)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun EmptyState(
    onAdd: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 64.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "설정된 예산이 없어요",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onAdd) {
                Text(
                    text = "예산 추가",
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
