package com.geonwoo.budget.ui.transaction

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import com.geonwoo.budget.ui.util.resolveString
import org.orbitmvi.orbit.compose.collectSideEffect
import com.geonwoo.budget.domain.model.Account
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.domain.model.localizedName
import com.geonwoo.budget.ui.component.CategoryIcon
import com.geonwoo.budget.ui.theme.Expense
import com.geonwoo.budget.ui.theme.Income
import com.geonwoo.budget.ui.theme.Transfer
import com.geonwoo.budget.util.formatMoney
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

private enum class AccountSheetTarget {
    FROM,
    TO,
}

@OptIn(ExperimentalMaterial3Api::class, kotlin.time.ExperimentalTime::class)
@Composable
fun TransactionEditScreen(
    onDone: () -> Unit,
    vm: TransactionEditViewModel = koinViewModel(),
) {
    val ui by vm.collectAsState()
    val categories = ui.categories
    val accounts = ui.accounts
    val settings = ui.settings
    val expenseCategories = ui.expenseCategories
    val incomeCategories = ui.incomeCategories
    val recentMemos = ui.recentMemos
    val snackbar = remember { SnackbarHostState() }

    vm.collectSideEffect { ev ->
        when (ev) {
            TxEditEvent.Done -> onDone()
            is TxEditEvent.Message -> snackbar.showSnackbar(ev.text.resolveString())
        }
    }

    val accent = when (ui.type) {
        TransactionType.INCOME -> Income
        TransactionType.EXPENSE -> Expense
        TransactionType.TRANSFER -> Transfer
    }

    var showAccountSheet by remember { mutableStateOf<AccountSheetTarget?>(null) }
    var showDefaultsSheet by remember { mutableStateOf(false) }
    var showDutchDialog by remember { mutableStateOf(false) }
    var memoFocused by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(if (ui.editingId == null) "새 내역" else "내역 수정")
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    if (ui.editingId == null) {
                        IconButton(onClick = { showDefaultsSheet = true }) {
                            Icon(
                                Icons.Filled.Tune,
                                contentDescription = "기본값 설정",
                            )
                        }
                    }
                    if (ui.canDelete) {
                        if (ui.type == TransactionType.EXPENSE) {
                            IconButton(onClick = { showDutchDialog = true }) {
                                Icon(
                                    Icons.Filled.Group,
                                    contentDescription = "더치페이 정산",
                                )
                            }
                        }
                        IconButton(onClick = { vm.onAction(TxEditAction.Delete) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "삭제",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    TextButton(
                        onClick = { vm.onAction(TxEditAction.Save) },
                        enabled = ui.canSave,
                    ) {
                        Text(
                            text = "저장",
                            fontWeight = FontWeight.SemiBold,
                            color = if (ui.canSave) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                .imePadding(),
        ) {
            TypeSegments(
                type = ui.type,
                onTypeChange = { vm.onAction(TxEditAction.SetType(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
            AmountField(
                amountText = ui.amountText,
                onChange = { vm.onAction(TxEditAction.SetAmount(it)) },
                accent = accent,
            )
            Spacer(Modifier.height(6.dp))
            QuickAmountRow(
                onAdd = { vm.onAction(TxEditAction.AddQuickAmount(it)) },
                onClear = { vm.onAction(TxEditAction.ClearAmount) },
            )
            Spacer(Modifier.height(10.dp))
            AccountRow(
                ui = ui,
                accounts = accounts,
                onPickFrom = { showAccountSheet = AccountSheetTarget.FROM },
                onPickTo = { showAccountSheet = AccountSheetTarget.TO },
            )
            Spacer(Modifier.height(8.dp))
            DateAndMemo(
                date = ui.date,
                memo = ui.memo,
                onDateChange = { vm.onAction(TxEditAction.SetDate(it)) },
                onMemoChange = { vm.onAction(TxEditAction.SetMemo(it)) },
                onMemoFocusChange = { memoFocused = it },
            )
            if (memoFocused && recentMemos.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                RecentMemoRow(
                    memos = recentMemos,
                    onPick = { vm.onAction(TxEditAction.SetMemo(it)) },
                )
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            if (ui.type != TransactionType.TRANSFER) {
                CategoryGrid(
                    categories = categories,
                    selectedId = ui.categoryId,
                    onSelect = { vm.onAction(TxEditAction.SetCategory(it)) },
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
    }

    if (showAccountSheet != null) {
        val sheet = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showAccountSheet = null },
            sheetState = sheet,
        ) {
            AccountList(
                accounts = accounts,
                selectedId = if (showAccountSheet == AccountSheetTarget.FROM) ui.accountId else ui.toAccountId,
                onPick = { id ->
                    if (showAccountSheet == AccountSheetTarget.FROM) {
                        vm.onAction(TxEditAction.SetAccount(id))
                    } else {
                        vm.onAction(TxEditAction.SetToAccount(id))
                    }
                    showAccountSheet = null
                },
            )
        }
    }

    if (showDefaultsSheet) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDefaultsSheet = false },
            sheetState = sheet,
        ) {
            DefaultsSettingsSheet(
                useLastUsed = settings.useLastUsedDefaults,
                onToggleLastUsed = { vm.onAction(TxEditAction.SetUseLastUsedDefaults(it)) },
                accounts = accounts,
                expenseCategories = expenseCategories,
                incomeCategories = incomeCategories,
                defExpCatId = settings.defaultExpenseCategoryId,
                defExpAccId = settings.defaultExpenseAccountId,
                defIncCatId = settings.defaultIncomeCategoryId,
                defIncAccId = settings.defaultIncomeAccountId,
                onSetExpenseDefault = { catId, accId ->
                    vm.onAction(TxEditAction.SetDefaultSelection(TransactionType.EXPENSE, catId, accId))
                },
                onSetIncomeDefault = { catId, accId ->
                    vm.onAction(TxEditAction.SetDefaultSelection(TransactionType.INCOME, catId, accId))
                },
            )
        }
    }

    if (showDutchDialog) {
        var reimbursedText by remember { mutableStateOf("") }
        val totalAmount = ui.amountText.toLongOrNull() ?: 0L
        AlertDialog(
            onDismissRequest = { showDutchDialog = false },
            title = { Text("더치페이 정산 반영") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "정산받은 금액을 입력하면 내 실제 지출만 남도록 차감합니다.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (totalAmount > 1L) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4).forEach { n ->
                                val share = totalAmount - (totalAmount / n)
                                FilterChip(
                                    selected = false,
                                    onClick = { reimbursedText = share.toString() },
                                    label = { Text("1/$n") },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reimbursedText,
                        onValueChange = { v -> reimbursedText = v.filter { it.isDigit() } },
                        label = { Text("돌려받은 금액 (원)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val v = reimbursedText.toLongOrNull() ?: 0L
                        if (v > 0L) vm.onAction(TxEditAction.ApplyDutchPay(v))
                        showDutchDialog = false
                    }
                ) {
                    Text("적용")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDutchDialog = false }) {
                    Text("취소")
                }
            },
        )
    }
}

@Composable
private fun TypeSegments(
    type: TransactionType,
    onTypeChange: (TransactionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        TransactionType.EXPENSE to "지출",
        TransactionType.INCOME to "수입",
        TransactionType.TRANSFER to "이체",
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (t, label) ->
            val selected = type == t
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .let {
                        if (selected) it.shadow(1.dp, RoundedCornerShape(18.dp)) else it
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent)
                    .clickable { onTypeChange(t) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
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
private fun AmountField(
    amountText: String,
    onChange: (String) -> Unit,
    accent: Color,
) {
    val transform = remember {
        VisualTransformation { input ->
            val raw = input.text
            val formatted = raw.toLongOrNull()?.let { formatMoney(it) } ?: raw
            TransformedText(
                AnnotatedString(formatted),
                object : OffsetMapping {
                    override fun originalToTransformed(offset: Int): Int = formatted.length
                    override fun transformedToOriginal(offset: Int): Int = raw.length
                },
            )
        }
    }
    BasicTextField(
        value = amountText,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        textStyle = TextStyle(
            color = accent,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        visualTransformation = transform,
        cursorBrush = SolidColor(accent),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                Box(contentAlignment = Alignment.CenterEnd) {
                    if (amountText.isEmpty()) {
                        Text(
                            text = "0",
                            color = MaterialTheme.colorScheme.outline,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    inner()
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "원",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}

@Composable
private fun AccountRow(
    ui: TxEditUiState,
    accounts: List<Account>,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
) {
    val from = accounts.find { it.id == ui.accountId }
    val to = accounts.find { it.id == ui.toAccountId }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccountChip(
            label = if (ui.type == TransactionType.TRANSFER) "출금" else "계좌",
            account = from,
            onClick = onPickFrom,
            modifier = Modifier.weight(1f),
        )
        if (ui.type == TransactionType.TRANSFER) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.padding(horizontal = 6.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AccountChip(
                label = "입금",
                account = to,
                onClick = onPickTo,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AccountChip(
    label: String,
    account: Account?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = account?.name ?: "선택",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun AccountList(
    accounts: List<Account>,
    selectedId: Long?,
    onPick: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = "계좌 선택",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        accounts.forEach { acc ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(acc.id) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryIcon(
                    iconKey = acc.iconKey,
                    color = Color(acc.colorArgb),
                    size = 36,
                )
                Spacer(Modifier.padding(start = 12.dp))
                Text(
                    text = acc.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selectedId == acc.id) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, kotlin.time.ExperimentalTime::class)
@Composable
private fun DateAndMemo(
    date: LocalDate,
    memo: String,
    onDateChange: (LocalDate) -> Unit,
    onMemoChange: (String) -> Unit,
    onMemoFocusChange: (Boolean) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }

    val fieldShape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .height(44.dp)
                .clip(fieldShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, fieldShape)
                .clickable { showPicker = true }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.CalendarMonth,
                contentDescription = "날짜",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${date.year}.${date.monthNumber}.${date.dayOfMonth}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = memo,
            onValueChange = onMemoChange,
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(fieldShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, fieldShape)
                .onFocusChanged { onMemoFocusChange(it.isFocused) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (memo.isEmpty()) {
                        Text(
                            text = "메모 입력",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                }
            },
        )
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            onDateChange(
                                Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date,
                            )
                        }
                        showPicker = false
                    },
                ) {
                    Text("확인", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("취소", color = MaterialTheme.colorScheme.onSurface)
                }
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
    onSelect: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            count = categories.size,
            key = { categories[it].id },
        ) { idx ->
            val c = categories[idx]
            val selected = c.id == selectedId
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    )
                    .let {
                        if (selected) {
                            it.border(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(12.dp),
                            )
                        } else {
                            it
                        }
                    }
                    .clickable {
                        focus.clearFocus()
                        onSelect(c.id)
                    }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CategoryIcon(
                    iconKey = c.iconKey,
                    color = Color(c.colorArgb),
                    size = 40,
                )
                Text(
                    text = c.localizedName(),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}


@Composable
private fun SoftPillButton(
    text: String,
    onClick: () -> Unit,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun QuickAmountRow(
    onAdd: (Long) -> Unit,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val steps = listOf(10_000L to "+1만", 50_000L to "+5만", 100_000L to "+10만")
        steps.forEach { (delta, label) ->
            SoftPillButton(text = label, onClick = { onAdd(delta) })
        }
        SoftPillButton(
            text = "초기화",
            onClick = onClear,
            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RecentMemoRow(
    memos: List<String>,
    onPick: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "최근",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        memos.forEach { memo ->
            SoftPillButton(
                text = memo,
                onClick = { onPick(memo) },
            )
        }
    }
}

@Composable
private fun DefaultsSettingsSheet(
    useLastUsed: Boolean,
    onToggleLastUsed: (Boolean) -> Unit,
    accounts: List<Account>,
    expenseCategories: List<Category>,
    incomeCategories: List<Category>,
    defExpCatId: Long?,
    defExpAccId: Long?,
    defIncCatId: Long?,
    defIncAccId: Long?,
    onSetExpenseDefault: (Long?, Long?) -> Unit,
    onSetIncomeDefault: (Long?, Long?) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "입력 기본값 설정",
            style = MaterialTheme.typography.titleLarge,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("마지막 사용 자동 선택", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "방금 저장한 계좌와 카테고리를 다음 입력 시 자동으로 선택합니다",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = useLastUsed, onCheckedChange = onToggleLastUsed)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text("지출 기본값", style = MaterialTheme.typography.titleMedium)
        Text("기본 계좌", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            accounts.forEach { acc ->
                FilterChip(
                    selected = defExpAccId == acc.id,
                    onClick = {
                        val next = if (defExpAccId == acc.id) null else acc.id
                        onSetExpenseDefault(defExpCatId, next)
                    },
                    label = { Text(acc.name) },
                )
            }
        }
        Text("기본 카테고리", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            expenseCategories.forEach { cat ->
                FilterChip(
                    selected = defExpCatId == cat.id,
                    onClick = {
                        val next = if (defExpCatId == cat.id) null else cat.id
                        onSetExpenseDefault(next, defExpAccId)
                    },
                    label = { Text(cat.localizedName()) },
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text("수입 기본값", style = MaterialTheme.typography.titleMedium)
        Text("기본 계좌", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            accounts.forEach { acc ->
                FilterChip(
                    selected = defIncAccId == acc.id,
                    onClick = {
                        val next = if (defIncAccId == acc.id) null else acc.id
                        onSetIncomeDefault(defIncCatId, next)
                    },
                    label = { Text(acc.name) },
                )
            }
        }
        Text("기본 카테고리", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            incomeCategories.forEach { cat ->
                FilterChip(
                    selected = defIncCatId == cat.id,
                    onClick = {
                        val next = if (defIncCatId == cat.id) null else cat.id
                        onSetIncomeDefault(next, defIncAccId)
                    },
                    label = { Text(cat.localizedName()) },
                )
            }
        }
    }
}
