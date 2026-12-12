package com.geonwoo.budget.ui.category

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import org.orbitmvi.orbit.compose.collectAsState
import androidx.compose.ui.platform.LocalContext
import com.geonwoo.budget.ui.util.asString
import org.orbitmvi.orbit.compose.collectSideEffect
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.ui.component.AppFab
import com.geonwoo.budget.ui.component.CategoryIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryListScreen(
    onBack: () -> Unit,
    onAdd: (TransactionType) -> Unit,
    onEdit: (Long, TransactionType) -> Unit,
    vm: CategoryListViewModel = hiltViewModel(),
) {
    val state by vm.collectAsState()
    val all = state.categories
    var tab by rememberSaveable { mutableStateOf(0) }
    var reorderMode by rememberSaveable { mutableStateOf(false) }
    val type = if (tab == 0) TransactionType.EXPENSE else TransactionType.INCOME
    val list = remember(all, tab) { all.filter { it.type == type } }
    val snackbar = remember { SnackbarHostState() }

    val context = LocalContext.current
    vm.collectSideEffect { ev ->
        when (ev) {
            is CategoryListEvent.Message -> snackbar.showSnackbar(ev.text.asString(context))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("카테고리") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    IconButton(onClick = { reorderMode = !reorderMode }) {
                        Icon(
                            imageVector = if (reorderMode) Icons.Filled.Check else Icons.Filled.SwapVert,
                            contentDescription = if (reorderMode) "순서 저장" else "순서 편집"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            AppFab(onClick = { onAdd(type) }, contentDescription = "추가")
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            PrimaryTabRow(
                selectedTabIndex = tab,
                contentColor = MaterialTheme.colorScheme.onSurface,
                indicator = {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tab),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
            ) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text("지출") },
                    selectedContentColor = MaterialTheme.colorScheme.onSurface,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text("수입") },
                    selectedContentColor = MaterialTheme.colorScheme.onSurface,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (list.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 64.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Text(
                        text = "카테고리가 없어요. + 버튼으로 추가해 주세요.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                var localList by remember(list) { mutableStateOf(list) }
                var draggingId by remember { mutableStateOf<Long?>(null) }
                var dragOffsetY by remember { mutableFloatStateOf(0f) }
                var rowHeightPx by remember { mutableIntStateOf(120) }

                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(
                        count = localList.size,
                        key = { localList[it].id },
                    ) { idx ->
                        val item = localList[idx]
                        val isDragging = draggingId == item.id
                        CategoryRow(
                            category = item,
                            reorderMode = reorderMode,
                            isDragging = isDragging,
                            dragTranslationY = if (isDragging) dragOffsetY else 0f,
                            onRowMeasured = { h -> if (h > 0) rowHeightPx = h },
                            onDragStart = {
                                draggingId = item.id
                                dragOffsetY = 0f
                            },
                            onDrag = { deltaY ->
                                dragOffsetY += deltaY
                                val threshold = rowHeightPx * 0.55f
                                val curIdx = localList.indexOfFirst { it.id == item.id }
                                if (curIdx >= 0) {
                                    if (dragOffsetY > threshold && curIdx < localList.lastIndex) {
                                        val mutable = localList.toMutableList()
                                        val moved = mutable.removeAt(curIdx)
                                        mutable.add(curIdx + 1, moved)
                                        localList = mutable
                                        dragOffsetY -= rowHeightPx
                                    } else if (dragOffsetY < -threshold && curIdx > 0) {
                                        val mutable = localList.toMutableList()
                                        val moved = mutable.removeAt(curIdx)
                                        mutable.add(curIdx - 1, moved)
                                        localList = mutable
                                        dragOffsetY += rowHeightPx
                                    }
                                }
                            },
                            onDragEnd = {
                                draggingId = null
                                dragOffsetY = 0f
                                vm.onAction(CategoryListAction.UpdateOrder(localList))
                            },
                            onClick = { onEdit(item.id, item.type) },
                            onDelete = { vm.onAction(CategoryListAction.Delete(item)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    reorderMode: Boolean,
    isDragging: Boolean,
    dragTranslationY: Float,
    onRowMeasured: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .onSizeChanged { onRowMeasured(it.height) }
            .graphicsLayer {
                translationY = dragTranslationY
                scaleX = if (isDragging) 1.02f else 1f
                scaleY = if (isDragging) 1.02f else 1f
            }
            .clip(RoundedCornerShape(if (isDragging) 14.dp else 0.dp))
            .background(
                if (isDragging) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent
            )
            .clickable(enabled = !reorderMode, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIcon(
            iconKey = category.iconKey,
            color = Color(category.colorArgb),
            size = 36,
        )
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (category.isDefault) {
                Text(
                    text = "기본",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (reorderMode) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .pointerInput(category.id) {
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
        } else if (!category.isDefault) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "삭제")
            }
        }
    }
}
