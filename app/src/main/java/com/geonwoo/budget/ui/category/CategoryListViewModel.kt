package com.geonwoo.budget.ui.category

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.R
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.ui.util.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

@Immutable
data class CategoryListState(
    val categories: List<Category> = emptyList(),
)

sealed interface CategoryListAction {
    data class Delete(val category: Category) : CategoryListAction
    data class Move(val list: List<Category>, val index: Int, val delta: Int) : CategoryListAction
    data class UpdateOrder(val ordered: List<Category>) : CategoryListAction
}

sealed interface CategoryListEvent {
    data class Message(val text: UiText) : CategoryListEvent
}

@HiltViewModel
class CategoryListViewModel @Inject constructor(
    private val repo: CategoryRepository,
) : ViewModel(), OrbitContainerHost<CategoryListState, CategoryListState, CategoryListEvent> {

    override val container = orbitContainer<CategoryListState, CategoryListEvent>(CategoryListState()) {
        repeatOnSubscription {
            repo.observeAll().collect { list ->
                reduce { state.copy(categories = list) }
            }
        }
    }

    fun onAction(action: CategoryListAction) = intent {
        when (action) {
            is CategoryListAction.Delete -> {
                if (action.category.isDefault) {
                    postSideEffect(CategoryListEvent.Message(UiText.Res(R.string.cat_msg_cannot_delete_default)))
                    return@intent
                }
                val n = repo.delete(action.category.id)
                if (n == 0) {
                    postSideEffect(CategoryListEvent.Message(UiText.Res(R.string.cat_msg_cannot_delete)))
                }
            }
            is CategoryListAction.Move -> {
                val targetIndex = action.index + action.delta
                if (action.index in action.list.indices && targetIndex in action.list.indices) {
                    repo.swapOrder(action.list[action.index], action.list[targetIndex])
                }
            }
            is CategoryListAction.UpdateOrder -> {
                repo.updateOrder(action.ordered)
            }
        }
    }
}
