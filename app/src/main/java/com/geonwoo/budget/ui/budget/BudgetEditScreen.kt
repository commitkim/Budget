package com.geonwoo.budget.ui.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.material3.Switch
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
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.localizedName
import com.geonwoo.budget.ui.component.CategoryIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetEditScreen(
    onDone: () -> Unit,
    vm: BudgetEditViewModel = hiltViewModel(),
) {
    val ui by vm.collectAsState()
    val cats = ui.categories
    val snackbar = remember { SnackbarHostState() }

    val context = LocalContext.current
    vm.collectSideEffect { ev ->
        when (ev) {
            BudgetEditEvent.Done -> onDone()
            is BudgetEditEvent.Message -> snackbar.showSnackbar(ev.text.asString(context))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Text(if (ui.editingId == null) "예산 추가" else "예산 수정")
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    if (ui.canDelete) {
                        IconButton(onClick = { vm.onAction(BudgetEditAction.Delete) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "삭제",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    TextButton(onClick = { vm.onAction(BudgetEditAction.Save) }) {
                        Text(
                            text = "저장",
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = ui.amountText,
                onValueChange = { vm.onAction(BudgetEditAction.SetAmount(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("예산 금액 (원)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LedgerScope.entries.forEach { scope ->
                    FilterChip(
                        selected = ui.ledgerScope == scope,
                        onClick = { vm.onAction(BudgetEditAction.SetLedgerScope(scope)) },
                        label = { Text(scope.label) },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "매월 동일하게 적용",
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = ui.applyAll,
                    onCheckedChange = { vm.onAction(BudgetEditAction.SetApplyAll(it)) },
                )
            }
            Text(
                text = if (ui.applyAll) {
                    "모든 월에 적용됩니다."
                } else {
                    "이번 달(${ui.yearMonth})에만 적용됩니다."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "적용 카테고리",
                style = MaterialTheme.typography.titleSmall,
            )
            CategoryGrid(
                categories = cats,
                selectedId = ui.categoryId,
                onSelect = { vm.onAction(BudgetEditAction.SetCategory(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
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
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            CategoryCell(
                label = "전체",
                selected = selectedId == null,
                onClick = { onSelect(null) },
                color = MaterialTheme.colorScheme.primary,
                iconKey = "wallet",
            )
        }
        items(
            count = categories.size,
            key = { categories[it].id },
        ) { idx ->
            val c = categories[idx]
            CategoryCell(
                label = c.localizedName(),
                selected = selectedId == c.id,
                onClick = { onSelect(c.id) },
                color = Color(c.colorArgb),
                iconKey = c.iconKey,
            )
        }
    }
}

@Composable
private fun CategoryCell(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    color: Color,
    iconKey: String,
) {
    val shape = RoundedCornerShape(12.dp)
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val base = Modifier
        .clip(shape)
        .background(bg)
    val bordered = if (selected) {
        base.border(1.5.dp, MaterialTheme.colorScheme.primary, shape)
    } else {
        base
    }

    Column(
        modifier = bordered
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CategoryIcon(
            iconKey = iconKey,
            color = color,
            size = 36,
        )
        Text(
            text = label,
            maxLines = 1,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun BoxStub() {
    Box(Modifier)
}
