package com.geonwoo.budget.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.ui.component.AppFab
import com.geonwoo.budget.ui.component.CategoryIcon
import com.geonwoo.budget.ui.theme.Expense
import com.geonwoo.budget.ui.theme.Income
import com.geonwoo.budget.util.formatMoney

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountListScreen(
    onAdd: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    vm: AccountListViewModel = koinViewModel(),
) {
    val s by vm.collectAsState()
    var reorderMode by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("자산") },
                actions = {
                    IconButton(onClick = { reorderMode = !reorderMode }) {
                        Icon(
                            imageVector = if (reorderMode) Icons.Filled.Check else Icons.Filled.SwapVert,
                            contentDescription = if (reorderMode) "순서 저장" else "순서 편집",
                        )
                    }
                    IconButton(onClick = onAdd) {
                        Icon(Icons.Filled.Add, contentDescription = "계좌 추가")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        if (s.groups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "계좌가 없어요\n+ 버튼으로 추가해 주세요",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    TotalCard(
                        total = s.total,
                        cashAssets = s.cashAssets,
                        cardDebt = s.cardDebt,
                        monthIncome = s.monthIncome,
                        monthExpense = s.monthExpense,
                    )
                }
                s.groups.forEach { group ->
                    item(key = "h_${group.type}") {
                        GroupHeader(type = group.type, total = group.groupTotal)
                    }
                    item(key = "g_${group.type}") {
                        var localItems by remember(group.items) { mutableStateOf(group.items) }
                        var draggingId by remember { mutableStateOf<Long?>(null) }
                        var dragOffsetY by remember { mutableFloatStateOf(0f) }
                        var cardHeightPx by remember { mutableIntStateOf(160) }

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            localItems.forEach { item ->
                                val isDragging = draggingId == item.account.id
                                AccountCard(
                                    item = item,
                                    reorderMode = reorderMode,
                                    isDragging = isDragging,
                                    dragTranslationY = if (isDragging) dragOffsetY else 0f,
                                    onCardMeasured = { h -> if (h > 0) cardHeightPx = h },
                                    onDragStart = {
                                        draggingId = item.account.id
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { deltaY ->
                                        dragOffsetY += deltaY
                                        val threshold = cardHeightPx * 0.55f
                                        val curIdx = localItems.indexOfFirst { it.account.id == item.account.id }
                                        if (curIdx >= 0) {
                                            if (dragOffsetY > threshold && curIdx < localItems.lastIndex) {
                                                val mutable = localItems.toMutableList()
                                                val moved = mutable.removeAt(curIdx)
                                                mutable.add(curIdx + 1, moved)
                                                localItems = mutable
                                                dragOffsetY -= cardHeightPx
                                            } else if (dragOffsetY < -threshold && curIdx > 0) {
                                                val mutable = localItems.toMutableList()
                                                val moved = mutable.removeAt(curIdx)
                                                mutable.add(curIdx - 1, moved)
                                                localItems = mutable
                                                dragOffsetY += cardHeightPx
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        draggingId = null
                                        dragOffsetY = 0f
                                        vm.onAction(AccountListAction.UpdateOrder(localItems))
                                    },
                                    onClick = { onOpenDetail(item.account.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TotalCard(
    total: Long,
    cashAssets: Long,
    cardDebt: Long,
    monthIncome: Long,
    monthExpense: Long,
) {
    val shape = RoundedCornerShape(20.dp)
    val tintTop = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .background(Brush.verticalGradient(listOf(tintTop, Color.Transparent)))
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (cardDebt > 0L) "순자산" else "총 자산",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "${formatMoney(total)} 원",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = if (total >= 0) MaterialTheme.colorScheme.onSurface else Expense,
        )
        if (cardDebt > 0L) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiniStat("보유 자산", cashAssets, Income)
                Spacer(Modifier.width(20.dp))
                MiniStat("카드 미결제", cardDebt, Expense)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiniStat("이번 달 수입", monthIncome, Income)
            Spacer(Modifier.width(20.dp))
            MiniStat("이번 달 지출", monthExpense, Expense)
        }
    }
}

@Composable
private fun MiniStat(
    label: String,
    amount: Long,
    color: Color,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = formatMoney(amount),
            style = MaterialTheme.typography.titleMedium,
            color = color,
        )
    }
}

@Composable
private fun GroupHeader(
    type: AccountType,
    total: Long,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = accountTypeLabel(type),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = formatMoney(total),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AccountCard(
    item: AccountSummary,
    reorderMode: Boolean,
    isDragging: Boolean,
    dragTranslationY: Float,
    onCardMeasured: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onClick: () -> Unit,
) {
    val a = item.account
    val cardShape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .zIndex(if (isDragging) 1f else 0f)
            .onSizeChanged { onCardMeasured(it.height) }
            .graphicsLayer {
                translationY = dragTranslationY
                scaleX = if (isDragging) 1.02f else 1f
                scaleY = if (isDragging) 1.02f else 1f
            }
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = if (isDragging) 1.5.dp else 0.8.dp,
                color = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = cardShape,
            )
            .clickable(enabled = !reorderMode, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryIcon(
                iconKey = a.iconKey,
                color = Color(a.colorArgb),
                size = 40,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = a.name,
                    style = MaterialTheme.typography.titleMedium,
                )
                val subParts = buildList {
                    add(a.ledgerScope.label)
                    if (a.type == AccountType.CARD && a.billingDay != null) {
                        add("매월 ${a.billingDay}일 결제")
                    }
                }
                Text(
                    text = subParts.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (reorderMode) {
                Box(
                    modifier = Modifier
                        .pointerInput(a.id) {
                            detectDragGestures(
                                onDragStart = { onDragStart() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDrag(dragAmount.y)
                                },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                            )
                        }
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "드래그하여 순서 변경",
                        tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val displayText = if (a.type == AccountType.CARD && item.balance < 0L) {
                    "청구 ${formatMoney(-item.balance)}"
                } else {
                    formatMoney(item.balance)
                }
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (item.balance >= 0) MaterialTheme.colorScheme.onSurface else Expense,
                )
            }
        }
        val monthlyTarget = a.monthlyTarget
        if (a.type == AccountType.CARD && monthlyTarget != null && monthlyTarget > 0L) {
            val ratio = (item.monthExpense.toFloat() / monthlyTarget.toFloat()).coerceIn(0f, 1f)
            val met = item.monthExpense >= monthlyTarget
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (met) Income else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                Text(
                    text = if (met) {
                        "실적 달성 (${formatMoney(item.monthExpense)} / ${formatMoney(monthlyTarget)})"
                    } else {
                        "실적 ${formatMoney(item.monthExpense)} / ${formatMoney(monthlyTarget)}원"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (met) Income else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (item.monthIncome > 0L || item.monthExpense > 0L) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                MiniDelta("수입", item.monthIncome, Income)
                MiniDelta("지출", item.monthExpense, Expense)
            }
        }
    }
}

@Composable
private fun MiniDelta(
    label: String,
    amount: Long,
    color: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = formatMoney(amount),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun accountTypeLabel(t: AccountType): String = when (t) {
    AccountType.CASH -> "현금"
    AccountType.BANK -> "통장"
    AccountType.CARD -> "카드"
    AccountType.SAVINGS -> "적금"
    AccountType.INVESTMENT -> "투자"
    AccountType.OTHER -> "기타"
}
