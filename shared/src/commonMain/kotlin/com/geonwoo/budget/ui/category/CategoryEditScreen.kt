package com.geonwoo.budget.ui.category

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.unit.dp
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.back
import budget.shared.generated.resources.cat_add_title
import budget.shared.generated.resources.cat_color_label
import budget.shared.generated.resources.cat_edit_title
import budget.shared.generated.resources.cat_icon_label
import budget.shared.generated.resources.cat_name_label
import budget.shared.generated.resources.delete
import budget.shared.generated.resources.save
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import com.geonwoo.budget.ui.util.resolveString
import org.orbitmvi.orbit.compose.collectSideEffect
import com.geonwoo.budget.ui.component.CategoryIcon
import com.geonwoo.budget.ui.component.iconFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryEditScreen(
    onDone: () -> Unit,
    vm: CategoryEditViewModel = koinViewModel(),
) {
    val ui by vm.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    vm.collectSideEffect { ev ->
        when (ev) {
            CategoryEditEvent.Done -> onDone()
            is CategoryEditEvent.Message -> snackbar.showSnackbar(ev.text.resolveString())
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (ui.editingId == null) Res.string.cat_add_title else Res.string.cat_edit_title))
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                actions = {
                    if (ui.canDelete) {
                        IconButton(onClick = { vm.onAction(CategoryEditAction.Delete) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(Res.string.delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    TextButton(onClick = { vm.onAction(CategoryEditAction.Save) }) {
                        Text(stringResource(Res.string.save), color = MaterialTheme.colorScheme.onSurface)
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CategoryIcon(
                    iconKey = ui.iconKey,
                    color = Color(ui.colorArgb),
                    size = 72,
                )
            }
            OutlinedTextField(
                value = ui.name,
                onValueChange = { vm.onAction(CategoryEditAction.SetName(it)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !ui.isDefault,
                label = { Text(stringResource(Res.string.cat_name_label)) },
                singleLine = true,
            )
            SectionLabel(stringResource(Res.string.cat_color_label))
            ColorRow(
                colors = ui.palette,
                selected = ui.colorArgb,
                onSelect = { vm.onAction(CategoryEditAction.SetColor(it)) },
            )
            SectionLabel(stringResource(Res.string.cat_icon_label))
            IconGrid(
                icons = ui.icons,
                selected = ui.iconKey,
                color = Color(ui.colorArgb),
                onSelect = { vm.onAction(CategoryEditAction.SetIcon(it)) },
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.titleSmall,
    )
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
                    .background(
                        if (sel) color else MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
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
