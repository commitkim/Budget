package com.geonwoo.budget.ui.account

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import org.orbitmvi.orbit.compose.collectAsState
import androidx.compose.ui.platform.LocalContext
import com.geonwoo.budget.ui.util.asString
import org.orbitmvi.orbit.compose.collectSideEffect
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.ui.component.CategoryIcon
import com.geonwoo.budget.ui.component.iconFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountEditScreen(
    onDone: () -> Unit,
    vm: AccountEditViewModel = hiltViewModel(),
) {
    val ui by vm.collectAsState()
    val linkableAccounts = ui.linkableAccounts
    val snackbar = remember { SnackbarHostState() }

    val context = LocalContext.current
    vm.collectSideEffect { ev ->
        when (ev) {
            AccountEditEvent.Done -> onDone()
            is AccountEditEvent.Message -> snackbar.showSnackbar(ev.text.asString(context))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(if (ui.editingId == null) "계좌 추가" else "계좌 수정")
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    if (ui.editingId != null && ui.editingId != 1L) {
                        IconButton(onClick = { vm.onAction(AccountEditAction.Delete) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "삭제",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    TextButton(onClick = { vm.onAction(AccountEditAction.Save) }) {
                        Text("저장", color = MaterialTheme.colorScheme.onSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CategoryIcon(
                    iconKey = ui.iconKey,
                    color = Color(ui.colorArgb),
                    size = 64,
                )
            }
            OutlinedTextField(
                value = ui.name,
                onValueChange = { vm.onAction(AccountEditAction.SetName(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("이름") },
                singleLine = true,
            )
            OutlinedTextField(
                value = ui.initialBalanceText,
                onValueChange = { vm.onAction(AccountEditAction.SetInitialBalance(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("초기 잔액 (원)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            SectionLabel("종류")
            TypeRow(
                selected = ui.type,
                onSelect = { vm.onAction(AccountEditAction.SetType(it)) },
            )
            SectionLabel("장부 구분")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LedgerScope.entries.forEach { scope ->
                    FilterChip(
                        selected = ui.ledgerScope == scope,
                        onClick = { vm.onAction(AccountEditAction.SetLedgerScope(scope)) },
                        label = { Text(scope.label) },
                    )
                }
            }
            if (ui.type == AccountType.CARD) {
                SectionLabel("신용카드 설정")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = ui.billingDayText,
                        onValueChange = { vm.onAction(AccountEditAction.SetBillingDay(it)) },
                        modifier = Modifier.weight(1f),
                        label = { Text("결제일 (1~31)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = ui.monthlyTargetText,
                        onValueChange = { vm.onAction(AccountEditAction.SetMonthlyTarget(it)) },
                        modifier = Modifier.weight(1.4f),
                        label = { Text("목표 실적 (원)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
                if (linkableAccounts.isNotEmpty()) {
                    Text(
                        text = "연결 출금 계좌",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        linkableAccounts.forEach { acc ->
                            FilterChip(
                                selected = ui.linkedAccountId == acc.id,
                                onClick = {
                                    val next = if (ui.linkedAccountId == acc.id) null else acc.id
                                    vm.onAction(AccountEditAction.SetLinkedAccount(next))
                                },
                                label = { Text(acc.name) },
                            )
                        }
                    }
                }
            }
            SectionLabel("색상")
            ColorRow(
                colors = ui.palette,
                selected = ui.colorArgb,
                onSelect = { vm.onAction(AccountEditAction.SetColor(it)) },
            )
            SectionLabel("아이콘")
            IconGrid(
                icons = ui.icons,
                selected = ui.iconKey,
                color = Color(ui.colorArgb),
                onSelect = { vm.onAction(AccountEditAction.SetIcon(it)) },
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionLabel(t: String) {
    Text(
        text = t,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.titleSmall,
    )
}

@Composable
private fun TypeRow(
    selected: AccountType,
    onSelect: (AccountType) -> Unit,
) {
    val types = listOf(
        AccountType.CASH to "현금",
        AccountType.BANK to "통장",
        AccountType.CARD to "카드",
        AccountType.SAVINGS to "적금",
        AccountType.INVESTMENT to "투자",
        AccountType.OTHER to "기타",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        types.forEach { (t, label) ->
            val sel = t == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (sel) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    )
                    .clickable { onSelect(t) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ColorRow(
    colors: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            count = colors.size,
            key = { colors[it] },
        ) { idx ->
            val argb = colors[idx]
            val isSel = argb == selected
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                        width = if (isSel) 3.dp else 0.dp,
                        color = MaterialTheme.colorScheme.onSurface,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(argb) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSel) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun IconGrid(
    icons: List<String>,
    selected: String,
    color: Color,
    onSelect: (String) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(6),
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(
            count = icons.size,
            key = { icons[it] },
        ) { idx ->
            val key = icons[idx]
            val sel = key == selected
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (sel) color else Color.Transparent)
                    .let {
                        if (!sel) {
                            it.border(
                                1.dp,
                                MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(12.dp),
                            )
                        } else {
                            it
                        }
                    }
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconFor(key),
                    contentDescription = key,
                    tint = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
