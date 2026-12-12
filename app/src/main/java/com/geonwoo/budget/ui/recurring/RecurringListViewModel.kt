package com.geonwoo.budget.ui.recurring

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.data.repository.RecurringRepository
import com.geonwoo.budget.domain.model.RecurringRule
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

@Immutable
data class RecurringListState(
    val items: List<RecurringRule> = emptyList(),
)

sealed interface RecurringListAction {
    data class Toggle(val rule: RecurringRule) : RecurringListAction
    data class Delete(val id: Long) : RecurringListAction
}

sealed interface RecurringListEvent

@HiltViewModel
class RecurringListViewModel @Inject constructor(
    private val repo: RecurringRepository,
) : ViewModel(), OrbitContainerHost<RecurringListState, RecurringListState, RecurringListEvent> {

    override val container = orbitContainer<RecurringListState, RecurringListEvent>(RecurringListState()) {
        repeatOnSubscription {
            repo.observeAll().collect { list ->
                reduce { state.copy(items = list) }
            }
        }
    }

    fun onAction(action: RecurringListAction) = intent {
        when (action) {
            is RecurringListAction.Toggle -> repo.update(action.rule.copy(isActive = !action.rule.isActive))
            is RecurringListAction.Delete -> repo.delete(action.id)
        }
    }
}
