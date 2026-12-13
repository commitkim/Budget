package com.geonwoo.budget.ui.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.backup_msg_backup_failed
import budget.shared.generated.resources.backup_msg_csv_exported
import budget.shared.generated.resources.backup_msg_csv_failed
import budget.shared.generated.resources.backup_msg_exported
import budget.shared.generated.resources.backup_msg_restore_failed
import budget.shared.generated.resources.backup_msg_restored
import com.geonwoo.budget.data.backup.BackupRepository
import com.geonwoo.budget.ui.util.UiText
import com.geonwoo.budget.util.nowEpochMillis
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

@Immutable
data class BackupState(
    val busy: Boolean = false,
)

sealed interface BackupAction {
    data object ExportJson : BackupAction
    data object ExportCsv : BackupAction
    data class ImportText(val text: String) : BackupAction
    data class ExportWritten(val count: Int, val isCsv: Boolean) : BackupAction
    data class FileError(val message: String, val isCsv: Boolean = false, val isRestore: Boolean = false) : BackupAction
}

sealed interface BackupEvent {
    data class SaveFile(
        val fileName: String,
        val mimeType: String,
        val content: String,
        val count: Int,
        val isCsv: Boolean,
    ) : BackupEvent

    data class ShowMessage(val message: UiText) : BackupEvent
}

class BackupViewModel(
    private val repo: BackupRepository,
) : ViewModel(), OrbitContainerHost<BackupState, BackupState, BackupEvent> {

    override val container = orbitContainer<BackupState, BackupEvent>(BackupState())

    fun onAction(action: BackupAction) = intent {
        when (action) {
            is BackupAction.ExportJson -> {
                reduce { state.copy(busy = true) }
                val r = repo.exportJsonString()
                reduce { state.copy(busy = false) }
                r.fold(
                    onSuccess = { (content, count) ->
                        postSideEffect(
                            BackupEvent.SaveFile(
                                fileName = "budget_${nowEpochMillis()}.json",
                                mimeType = "application/json",
                                content = content,
                                count = count,
                                isCsv = false,
                            )
                        )
                    },
                    onFailure = { e ->
                        postSideEffect(
                            BackupEvent.ShowMessage(
                                UiText.Res(Res.string.backup_msg_backup_failed, e.message ?: "")
                            )
                        )
                    },
                )
            }
            is BackupAction.ExportCsv -> {
                reduce { state.copy(busy = true) }
                val r = repo.exportCsvString()
                reduce { state.copy(busy = false) }
                r.fold(
                    onSuccess = { (content, count) ->
                        postSideEffect(
                            BackupEvent.SaveFile(
                                fileName = "budget_${nowEpochMillis()}.csv",
                                mimeType = "text/csv",
                                content = content,
                                count = count,
                                isCsv = true,
                            )
                        )
                    },
                    onFailure = { e ->
                        postSideEffect(
                            BackupEvent.ShowMessage(
                                UiText.Res(Res.string.backup_msg_csv_failed, e.message ?: "")
                            )
                        )
                    },
                )
            }
            is BackupAction.ImportText -> {
                reduce { state.copy(busy = true) }
                val r = repo.importJsonString(action.text)
                reduce { state.copy(busy = false) }
                r.fold(
                    onSuccess = { count ->
                        postSideEffect(
                            BackupEvent.ShowMessage(UiText.Res(Res.string.backup_msg_restored, count))
                        )
                    },
                    onFailure = { e ->
                        postSideEffect(
                            BackupEvent.ShowMessage(
                                UiText.Res(Res.string.backup_msg_restore_failed, e.message ?: "")
                            )
                        )
                    },
                )
            }
            is BackupAction.ExportWritten -> {
                val res = if (action.isCsv) Res.string.backup_msg_csv_exported else Res.string.backup_msg_exported
                postSideEffect(BackupEvent.ShowMessage(UiText.Res(res, action.count)))
            }
            is BackupAction.FileError -> {
                val res = when {
                    action.isRestore -> Res.string.backup_msg_restore_failed
                    action.isCsv -> Res.string.backup_msg_csv_failed
                    else -> Res.string.backup_msg_backup_failed
                }
                postSideEffect(BackupEvent.ShowMessage(UiText.Res(res, action.message)))
            }
        }
    }
}
