package com.geonwoo.budget.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.back
import budget.shared.generated.resources.backup_desc
import budget.shared.generated.resources.backup_export_csv
import budget.shared.generated.resources.backup_export_json
import budget.shared.generated.resources.backup_restore
import budget.shared.generated.resources.backup_title
import com.geonwoo.budget.ui.util.resolveString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    vm: BackupViewModel = koinViewModel(),
) {
    val state by vm.collectAsState()
    val busy = state.busy
    val snackbar = remember { SnackbarHostState() }
    val fileLauncher = rememberBackupFileLauncher()

    vm.collectSideEffect { event ->
        when (event) {
            is BackupEvent.SaveFile -> {
                fileLauncher.saveFile(
                    fileName = event.fileName,
                    mimeType = event.mimeType,
                    content = event.content,
                    onSuccess = { vm.onAction(BackupAction.ExportWritten(event.count, event.isCsv)) },
                    onError = { msg -> vm.onAction(BackupAction.FileError(msg, isCsv = event.isCsv)) },
                )
            }
            is BackupEvent.ShowMessage -> snackbar.showSnackbar(event.message.resolveString())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.backup_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(Res.string.back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(Res.string.backup_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { vm.onAction(BackupAction.ExportJson) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
            ) {
                Text(stringResource(Res.string.backup_export_json))
            }
            OutlinedButton(
                onClick = { vm.onAction(BackupAction.ExportCsv) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
            ) {
                Text(
                    text = stringResource(Res.string.backup_export_csv),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            OutlinedButton(
                onClick = {
                    fileLauncher.openJsonFile(
                        onLoaded = { text -> vm.onAction(BackupAction.ImportText(text)) },
                        onError = { msg -> vm.onAction(BackupAction.FileError(msg, isRestore = true)) },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
            ) {
                Text(
                    text = stringResource(Res.string.backup_restore),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (busy) {
                Spacer(modifier = Modifier.height(8.dp))
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}
