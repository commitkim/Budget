package com.geonwoo.budget.ui.category

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.cat_msg_cannot_delete
import budget.shared.generated.resources.cat_msg_enter_name
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.ui.util.UiText
import com.geonwoo.budget.ui.component.iconKeys
import com.geonwoo.budget.ui.theme.CategoryPalette
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

@Immutable
data class CategoryEditUiState(
    val editingId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val name: String = "",
    val colorArgb: Int = CategoryPalette[0].toArgb(),
    val iconKey: String = iconKeys.first(),
    val isDefault: Boolean = false,
    val canDelete: Boolean = false,
    val palette: List<Int> = CategoryPalette.map { it.toArgb() },
    val icons: List<String> = iconKeys,
)

sealed interface CategoryEditAction {
    data class SetName(val name: String) : CategoryEditAction
    data class SetColor(val colorArgb: Int) : CategoryEditAction
    data class SetIcon(val iconKey: String) : CategoryEditAction
    data object Save : CategoryEditAction
    data object Delete : CategoryEditAction
}

sealed interface CategoryEditEvent {
    data object Done : CategoryEditEvent
    data class Message(val text: UiText) : CategoryEditEvent
}

class CategoryEditViewModel(
    savedState: SavedStateHandle,
    private val repo: CategoryRepository,
) : ViewModel(), OrbitContainerHost<CategoryEditUiState, CategoryEditUiState, CategoryEditEvent> {

    private val typeArg: TransactionType = savedState.get<String>("type")
        ?.let { runCatching { TransactionType.valueOf(it) }.getOrNull() }
        ?: TransactionType.EXPENSE

    private val idArg: Long? = savedState.get<String>("id")?.toLongOrNull()

    override val container = orbitContainer<CategoryEditUiState, CategoryEditEvent>(
        CategoryEditUiState(type = typeArg)
    ) {
        if (idArg != null) {
            val c = repo.findById(idArg) ?: return@orbitContainer
            reduce {
                state.copy(
                    editingId = c.id,
                    type = c.type,
                    name = c.name,
                    colorArgb = c.colorArgb,
                    iconKey = c.iconKey,
                    isDefault = c.isDefault,
                    canDelete = !c.isDefault,
                )
            }
        }
    }

    fun onAction(action: CategoryEditAction) = intent {
        when (action) {
            is CategoryEditAction.SetName -> reduce { state.copy(name = action.name) }
            is CategoryEditAction.SetColor -> reduce { state.copy(colorArgb = action.colorArgb) }
            is CategoryEditAction.SetIcon -> reduce { state.copy(iconKey = action.iconKey) }
            CategoryEditAction.Save -> {
                val s = state
                if (s.name.isBlank()) {
                    postSideEffect(CategoryEditEvent.Message(UiText.Res(Res.string.cat_msg_enter_name)))
                    return@intent
                }
                if (s.editingId == null) {
                    repo.add(s.name.trim(), s.type, s.colorArgb, s.iconKey)
                } else {
                    val current = repo.findById(s.editingId) ?: return@intent
                    repo.update(
                        Category(
                            id = current.id,
                            name = s.name.trim(),
                            type = current.type,
                            colorArgb = s.colorArgb,
                            iconKey = s.iconKey,
                            sortOrder = current.sortOrder,
                            isDefault = current.isDefault,
                        ),
                    )
                }
                postSideEffect(CategoryEditEvent.Done)
            }
            CategoryEditAction.Delete -> {
                val id = state.editingId ?: return@intent
                val n = repo.delete(id)
                if (n == 0) {
                    postSideEffect(CategoryEditEvent.Message(UiText.Res(Res.string.cat_msg_cannot_delete)))
                } else {
                    postSideEffect(CategoryEditEvent.Done)
                }
            }
        }
    }
}
