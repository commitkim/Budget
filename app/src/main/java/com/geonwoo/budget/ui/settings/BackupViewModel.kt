package com.geonwoo.budget.ui.settings

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.data.backup.BackupRepository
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
    data class ShowMessage(val message: String) : BackupEvent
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
                    onSuccess = { count -> postSideEffect(BackupEvent.ShowMessage("백업 완료 (거래 ${count}건)")) },
                    onFailure = { e -> postSideEffect(BackupEvent.ShowMessage("백업 실패: ${e.message ?: "알 수 없는 오류"}")) }
                )
            }
            is BackupAction.ExportCsv -> {
                reduce { state.copy(busy = true) }
                val r = repo.exportCsv(action.uri)
                reduce { state.copy(busy = false) }
                r.fold(
                    onSuccess = { count -> postSideEffect(BackupEvent.ShowMessage("CSV 내보내기 완료 (거래 ${count}건)")) },
                    onFailure = { e -> postSideEffect(BackupEvent.ShowMessage("CSV 내보내기 실패: ${e.message ?: "알 수 없는 오류"}")) }
                )
            }
            is BackupAction.Import -> {
                reduce { state.copy(busy = true) }
                val r = repo.import(action.uri)
                reduce { state.copy(busy = false) }
                r.fold(
                    onSuccess = { count -> postSideEffect(BackupEvent.ShowMessage("복원 완료 (거래 ${count}건)")) },
                    onFailure = { e -> postSideEffect(BackupEvent.ShowMessage("복원 실패: ${e.message ?: "알 수 없는 오류"}")) }
                )
            }
        }
    }
}
