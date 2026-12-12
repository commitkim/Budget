package com.geonwoo.budget.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import org.orbitmvi.orbit.compose.collectAsState
import androidx.compose.ui.platform.LocalContext
import com.geonwoo.budget.ui.util.asString
import org.orbitmvi.orbit.compose.collectSideEffect
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.ui.component.CategoryIcon
import com.geonwoo.budget.ui.component.MonthSwitcher
import com.geonwoo.budget.ui.component.groupByDay
import com.geonwoo.budget.ui.component.transactionDailyList
import com.geonwoo.budget.ui.theme.Expense
import com.geonwoo.budget.ui.theme.Income
import com.geonwoo.budget.util.formatMoney

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onClickTx: (Long) -> Unit,
    vm: AccountDetailViewModel = hiltViewModel(),
) {
    val s by vm.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    val context = LocalContext.current
    vm.collectSideEffect { event ->
        when (event) {
            is AccountDetailEvent.ShowMessage -> snackbar.showSnackbar(event.message.asString(context))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(s.account?.name.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    if (s.account != null) {
                        IconButton(onClick = { onEdit(s.accountId) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "편집")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            BalanceCard(s, onSettleCard = { vm.onAction(AccountDetailAction.SettleCardBill) })
            MonthSwitcher(
                yearMonth = s.yearMonth,
                onPrev = { vm.onAction(AccountDetailAction.PrevMonth) },
                onNext = { vm.onAction(AccountDetailAction.NextMonth) },
            )
            MonthSummary(
                income = s.monthIncome,
                expense = s.monthExpense,
            )
            val groups = remember(s.transactions) { groupByDay(s.transactions) }
            if (groups.isEmpty()) {
                Spacer(Modifier.padding(16.dp))
                Text(
                    text = "이 달 거래가 없어요",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                ) {
                    transactionDailyList(groups, onClickTx)
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(
    s: AccountDetailUiState,
    onSettleCard: () -> Unit,
) {
    val a = s.account ?: return
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIcon(
            iconKey = a.iconKey,
            color = Color(a.colorArgb),
            size = 48,
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = a.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (a.type == AccountType.CARD && s.balance < 0L) {
                    "청구 ${formatMoney(-s.balance)} 원"
                } else {
                    "${formatMoney(s.balance)} 원"
                },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (s.balance >= 0) MaterialTheme.colorScheme.onSurface else Expense,
            )
        }
        if (a.type == AccountType.CARD && s.balance < 0L) {
            Button(onClick = onSettleCard) {
                Text("정산")
            }
        }
    }
}

@Composable
private fun MonthSummary(
    income: Long,
    expense: Long,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "수입",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatMoney(income),
                style = MaterialTheme.typography.titleMedium,
                color = Income,
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "지출",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatMoney(expense),
                style = MaterialTheme.typography.titleMedium,
                color = Expense,
            )
        }
    }
}
