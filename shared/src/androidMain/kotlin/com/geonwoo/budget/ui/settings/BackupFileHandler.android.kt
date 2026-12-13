package com.geonwoo.budget.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

private class PendingSave(
    val content: String,
    val onSuccess: () -> Unit,
    val onError: (String) -> Unit,
)

private class PendingOpen(
    val onLoaded: (String) -> Unit,
    val onError: (String) -> Unit,
)

@Composable
actual fun rememberBackupFileLauncher(): BackupFileLauncher {
    val context = LocalContext.current
    var pendingSave by remember { mutableStateOf<PendingSave?>(null) }
    var pendingOpen by remember { mutableStateOf<PendingOpen?>(null) }

    val jsonSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val task = pendingSave
        pendingSave = null
        if (uri != null && task != null) {
            runCatching {
                val out = context.contentResolver.openOutputStream(uri, "wt")
                    ?: error("Unable to open output stream")
                out.use { it.write(task.content.toByteArray(Charsets.UTF_8)) }
            }.fold(
                onSuccess = { task.onSuccess() },
                onFailure = { e -> task.onError(e.message ?: "") },
            )
        }
    }

    val csvSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val task = pendingSave
        pendingSave = null
        if (uri != null && task != null) {
            runCatching {
                val out = context.contentResolver.openOutputStream(uri, "wt")
                    ?: error("Unable to open output stream")
                out.use { it.write(task.content.toByteArray(Charsets.UTF_8)) }
            }.fold(
                onSuccess = { task.onSuccess() },
                onFailure = { e -> task.onError(e.message ?: "") },
            )
        }
    }

    val openLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val task = pendingOpen
        pendingOpen = null
        if (uri != null && task != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: error("Unable to open input stream")
            }.fold(
                onSuccess = { text -> task.onLoaded(text) },
                onFailure = { e -> task.onError(e.message ?: "") },
            )
        }
    }

    return remember {
        object : BackupFileLauncher {
            override fun saveFile(
                fileName: String,
                mimeType: String,
                content: String,
                onSuccess: () -> Unit,
                onError: (String) -> Unit,
            ) {
                pendingSave = PendingSave(content, onSuccess, onError)
                if (mimeType == "text/csv") {
                    csvSaveLauncher.launch(fileName)
                } else {
                    jsonSaveLauncher.launch(fileName)
                }
            }

            override fun openJsonFile(
                onLoaded: (String) -> Unit,
                onError: (String) -> Unit,
            ) {
                pendingOpen = PendingOpen(onLoaded, onError)
                openLauncher.launch(arrayOf("application/json", "*/*"))
            }
        }
    }
}
