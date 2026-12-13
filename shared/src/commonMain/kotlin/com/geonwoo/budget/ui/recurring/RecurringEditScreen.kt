package com.geonwoo.budget.ui.recurring

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import com.geonwoo.budget.ui.util.resolveString
import org.orbitmvi.orbit.compose.collectSideEffect
import com.geonwoo.budget.domain.model.Account
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.Frequency
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.domain.model.localizedName
import com.geonwoo.budget.ui.component.CategoryIcon
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringEditScreen(
    onDone: () -> Unit,
    vm: RecurringEditViewModel = koinViewModel(),
) {
    val ui by vm.collectAsState()
    val cats = ui.categories
    val accs = ui.accounts
    val snackbar = remember { SnackbarHostState() }

    vm.collectSideEffect { ev ->
        when (ev) {
            RecurringEditEvent.Done -> onDone()
            is RecurringEditEvent.Message -> snackbar.showSnackbar(ev.text.resolveString())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (ui.editingId != null) "반복 거래 수정" else "반복 거래 추가") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    if (ui.canDelete) {
                        IconButton(onClick = { vm.onAction(RecurringEditAction.Delete) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "삭제")
                        }
                    }
                    TextButton(onClick = { vm.onAction(RecurringEditAction.Save) }) {
                        Text("저장")
                    }
                },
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TypeRow(ui.type) { vm.onAction(RecurringEditAction.SetType(it)) }
            OutlinedTextField(
                value = ui.amountText,
                onValueChange = { vm.onAction(RecurringEditAction.SetAmount(it)) },
                label = { Text("금액") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = ui.memo,
                onValueChange = { vm.onAction(RecurringEditAction.SetMemo(it)) },
                label = { Text("메모") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FrequencyRow(ui.frequency) { vm.onAction(RecurringEditAction.SetFrequency(it)) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = ui.intervalCount.toString(),
                    onValueChange = { v -> v.toIntOrNull()?.let { vm.onAction(RecurringEditAction.SetInterval(it)) } },
                    label = { Text("간격") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                if (ui.frequency == Frequency.MONTHLY) {
                    Spacer(Modifier.padding(start = 12.dp))
                    OutlinedTextField(
                        value = (ui.dayOfMonthOrWeek ?: 1).toString(),
                        onValueChange = { v -> vm.onAction(RecurringEditAction.SetDay(v.toIntOrNull())) },
                        label = { Text("일자") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            DatePickerField(label = "시작일", date = ui.startDate, onChange = { vm.onAction(RecurringEditAction.SetStartDate(it)) })
            EndDateField(date = ui.endDate, onChange = { vm.onAction(RecurringEditAction.SetEndDate(it)) })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("활성", modifier = Modifier.weight(1f))
                Switch(checked = ui.isActive, onCheckedChange = { vm.onAction(RecurringEditAction.SetActive(it)) })
            }
            if (ui.type != TransactionType.TRANSFER) {
                Text("카테고리", style = MaterialTheme.typography.titleSmall)
                CategoryGrid(cats, ui.categoryId) { vm.onAction(RecurringEditAction.SetCategory(it)) }
            }
            Text(
                if (ui.type == TransactionType.TRANSFER) "출금 계좌" else "계좌",
                style = MaterialTheme.typography.titleSmall,
            )
            AccountRow(accs, ui.accountId) { vm.onAction(RecurringEditAction.SetAccount(it)) }
            if (ui.type == TransactionType.TRANSFER) {
                Text("입금 계좌", style = MaterialTheme.typography.titleSmall)
                AccountRow(accs.filter { it.id != ui.accountId }, ui.toAccountId) { vm.onAction(RecurringEditAction.SetToAccount(it)) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TypeRow(type: TransactionType, onChange: (TransactionType) -> Unit) {
    val opts = listOf(
        TransactionType.EXPENSE to "지출",
        TransactionType.INCOME to "수입",
        TransactionType.TRANSFER to "이체",
    )
    SingleChoiceSegmentedButtonRow {
        opts.forEachIndexed { idx, (t, label) ->
            SegmentedButton(
                selected = type == t,
                onClick = { onChange(t) },
                shape = SegmentedButtonDefaults.itemShape(idx, opts.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) { Text(label) }
        }
    }
}

@Composable
private fun FrequencyRow(freq: Frequency, onChange: (Frequency) -> Unit) {
    val opts = listOf(
        Frequency.DAILY to "일",
        Frequency.WEEKLY to "주",
        Frequency.MONTHLY to "월",
        Frequency.YEARLY to "년",
    )
    SingleChoiceSegmentedButtonRow {
        opts.forEachIndexed { idx, (f, label) ->
            SegmentedButton(
                selected = freq == f,
                onClick = { onChange(f) },
                shape = SegmentedButtonDefaults.itemShape(idx, opts.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) { Text(label) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, kotlin.time.ExperimentalTime::class)
@Composable
private fun DatePickerField(label: String, date: LocalDate, onChange: (LocalDate) -> Unit) {
    var show by remember { mutableStateOf(false) }
    val text = "${date.year}.${date.monthNumber}.${date.dayOfMonth}"
    OutlinedTextField(
        value = text,
        onValueChange = {},
        readOnly = true,
        enabled = false,
        label = { Text(label) },
        modifier = Modifier
            .fillMaxWidth()
            .clickable { show = true },
    )
    if (show) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
        )
        DatePickerDialog(
            onDismissRequest = { show = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onChange(Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date)
                    }
                    show = false
                }) { Text("확인") }
            },
            dismissButton = {
                TextButton(onClick = { show = false }) { Text("취소") }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, kotlin.time.ExperimentalTime::class)
@Composable
private fun EndDateField(date: LocalDate?, onChange: (LocalDate?) -> Unit) {
    var show by remember { mutableStateOf(false) }
    val text = if (date != null) "${date.year}.${date.monthNumber}.${date.dayOfMonth}" else ""
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text("종료일 (선택)") },
            modifier = Modifier
                .weight(1f)
                .clickable { show = true },
        )
        TextButton(onClick = { onChange(null) }) {
            Text("없음")
        }
    }
    if (show) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds(),
        )
        DatePickerDialog(
            onDismissRequest = { show = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onChange(Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date)
                    }
                    show = false
                }) { Text("확인") }
            },
            dismissButton = {
                TextButton(onClick = { show = false }) { Text("취소") }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun CategoryGrid(
    categories: List<Category>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(categories, key = { it.id }) { c ->
            val selected = c.id == selectedId
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .then(
                        if (selected) {
                            Modifier.border(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(12.dp),
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelect(c.id) }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CategoryIcon(c.iconKey, Color(c.colorArgb), size = 32)
                Text(c.localizedName(), maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun AccountRow(
    accounts: List<Account>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        accounts.forEach { a ->
            val selected = a.id == selectedId
            val base = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            Box(
                modifier = (if (!selected) {
                    base.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                } else {
                    base
                })
                    .clickable { onSelect(a.id) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    a.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
