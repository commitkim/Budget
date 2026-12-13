package com.geonwoo.budget.ui.settings

import android.net.Uri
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
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

@Immutable
data class BackupState(
    val busy: Boolean = false,
)

sealed interface BackupAction {
    data class Export(val uri: Uri) : BackupAction
    data class ExportCsv(val uri: Uri) : BackupAction
    data class Import(val uri: Uri) : BackupAction
}

sealed interface BackupEvent {
    data class ShowMessage(val message: UiText) : BackupEvent
}

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val repo: BackupRepository
) : ViewModel(), OrbitContainerHost<BackupState, BackupState, BackupEvent> {

    override val container = orbitContainer<BackupState, BackupEvent>(BackupState())

    fun onAction(action: BackupAction) = intent {
        when (action) {
            is BackupAction.Export -> {
                reduce { state.copy(busy = true) }
                val r = repo.export(action.uri)
                reduce { state.copy(busy = false) }
                r.fold(
                    onSuccess = { count -> postSideEffect(BackupEvent.ShowMessage(UiText.Res(Res.string.backup_msg_exported, count))) },
                    onFailure = { e ->
                        postSideEffect(
                            BackupEvent.ShowMessage(
                                if (e.message != null) UiText.Res(Res.string.backup_msg_backup_failed, e.message!!)
                                else UiText.Res(Res.string.backup_msg_backup_failed, "")
                            )
                        )
                    }
                )
            }
            is BackupAction.ExportCsv -> {
                reduce { state.copy(busy = true) }
                val r = repo.exportCsv(action.uri)
                reduce { state.copy(busy = false) }
                r.fold(
                    onSuccess = { count -> postSideEffect(BackupEvent.ShowMessage(UiText.Res(Res.string.backup_msg_csv_exported, count))) },
                    onFailure = { e ->
                        postSideEffect(
                            BackupEvent.ShowMessage(
                                UiText.Res(Res.string.backup_msg_csv_failed, e.message ?: "")
                            )
                        )
                    }
                )
            }
            is BackupAction.Import -> {
                reduce { state.copy(busy = true) }
                val r = repo.import(action.uri)
                reduce { state.copy(busy = false) }
                r.fold(
                    onSuccess = { count -> postSideEffect(BackupEvent.ShowMessage(UiText.Res(Res.string.backup_msg_restored, count))) },
                    onFailure = { e ->
                        postSideEffect(
                            BackupEvent.ShowMessage(
                                UiText.Res(Res.string.backup_msg_restore_failed, e.message ?: "")
                            )
                        )
                    }
                )
            }
        }
    }
}
