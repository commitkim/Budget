package com.geonwoo.budget.ui.settings

import androidx.compose.runtime.Composable

interface BackupFileLauncher {
    fun saveFile(
        fileName: String,
        mimeType: String,
        content: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    )

    fun openJsonFile(
        onLoaded: (String) -> Unit,
        onError: (String) -> Unit,
    )
}

@Composable
expect fun rememberBackupFileLauncher(): BackupFileLauncher
