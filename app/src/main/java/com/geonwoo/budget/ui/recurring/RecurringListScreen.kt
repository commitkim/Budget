package com.geonwoo.budget.ui.recurring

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import org.orbitmvi.orbit.compose.collectAsState
import com.geonwoo.budget.domain.model.Frequency
import com.geonwoo.budget.domain.model.RecurringRule
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.ui.component.AppFab
import com.geonwoo.budget.ui.theme.Expense
import com.geonwoo.budget.ui.theme.Income
import com.geonwoo.budget.ui.theme.Transfer
import com.geonwoo.budget.util.formatMoney

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringListScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    vm: RecurringListViewModel = hiltViewModel(),
) {
    val state by vm.collectAsState()
    val items = state.items

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("반복 거래") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    IconButton(onClick = onAdd) {
                        Icon(Icons.Filled.Add, contentDescription = "추가")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        floatingActionButton = {
            AppFab(onClick = onAdd, contentDescription = "추가")
        },
    ) { padding ->
        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(top = 64.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = "설정된 반복 거래가 없어요",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(
                    count = items.size,
                    key = { items[it].id },
                ) { idx ->
                    val r = items[idx]
                    RuleRow(
                        rule = r,
                        onClick = { onEdit(r.id) },
                        onToggle = { vm.onAction(RecurringListAction.Toggle(r)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleRow(
    rule: RecurringRule,
    onClick: () -> Unit,
    onToggle: () -> Unit,
) {
    val color = when (rule.type) {
        TransactionType.EXPENSE -> Expense
        TransactionType.INCOME -> Income
        TransactionType.TRANSFER -> Transfer
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = rule.memo.ifBlank { typeLabel(rule.type) },
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "${freqLabel(rule)} • 다음 ${rule.nextDueDate}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = formatMoney(rule.amount),
            color = color,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = rule.isActive,
            onCheckedChange = { onToggle() },
        )
    }
}

private fun typeLabel(t: TransactionType): String = when (t) {
    TransactionType.EXPENSE -> "지출"
    TransactionType.INCOME -> "수입"
    TransactionType.TRANSFER -> "이체"
}

private fun freqLabel(r: RecurringRule): String = when (r.frequency) {
    Frequency.DAILY -> "매 ${r.intervalCount}일"
    Frequency.WEEKLY -> "매 ${r.intervalCount}주"
    Frequency.MONTHLY -> {
        val dayStr = r.dayOfMonthOrWeek?.let { " (${it}일)" } ?: ""
        "매 ${r.intervalCount}개월$dayStr"
    }
    Frequency.YEARLY -> "매 ${r.intervalCount}년"
}
