package com.geonwoo.budget.ui.budget

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.R
import com.geonwoo.budget.data.repository.BudgetRepository
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.ui.util.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@Immutable
data class BudgetEditUiState(
    val editingId: Long? = null,
    val categoryId: Long? = null,
    val yearMonth: String = "ALL",
    val applyAll: Boolean = true,
    val amountText: String = "",
    val ledgerScope: LedgerScope = LedgerScope.ALLOWANCE,
    val canDelete: Boolean = false,
    val categories: List<Category> = emptyList(),
)

sealed interface BudgetEditAction {
    data class SetCategory(val id: Long?) : BudgetEditAction
    data class SetApplyAll(val applyAll: Boolean) : BudgetEditAction
    data class SetAmount(val value: String) : BudgetEditAction
    data class SetLedgerScope(val scope: LedgerScope) : BudgetEditAction
    data object Save : BudgetEditAction
    data object Delete : BudgetEditAction
}

sealed interface BudgetEditEvent {
    data object Done : BudgetEditEvent
    data class Message(val text: UiText) : BudgetEditEvent
}

@HiltViewModel
class BudgetEditViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repo: BudgetRepository,
    private val categoryRepo: CategoryRepository,
    ledgerScopeSelection: LedgerScopeSelection,
) : ViewModel(), OrbitContainerHost<BudgetEditUiState, BudgetEditUiState, BudgetEditEvent> {

    private val ymFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM")
    private val idArg: Long? = savedState.get<String>("id")?.toLongOrNull()
    private val categoryArg: Long? = savedState.get<String>("categoryId")?.toLongOrNull()

    override val container = orbitContainer<BudgetEditUiState, BudgetEditEvent>(
        BudgetEditUiState(
            editingId = idArg,
            categoryId = categoryArg,
            ledgerScope = ledgerScopeSelection.flow.value.toScopeOrDefault(),
            canDelete = idArg != null,
        )
    ) {
        if (idArg != null) {
            val b = repo.findById(idArg)
            if (b != null) {
                reduce {
                    state.copy(
                        editingId = b.id,
                        categoryId = b.categoryId,
                        yearMonth = b.yearMonth,
                        applyAll = b.yearMonth == "ALL",
                        amountText = b.amount.toString(),
                        ledgerScope = b.ledgerScope,
                        canDelete = true,
                    )
                }
            }
        }
        repeatOnSubscription {
            categoryRepo.observeByType(TransactionType.EXPENSE).collect { cats ->
                reduce { state.copy(categories = cats) }
            }
        }
    }

    fun onAction(action: BudgetEditAction) = intent {
        when (action) {
            is BudgetEditAction.SetCategory -> reduce { state.copy(categoryId = action.id) }
            is BudgetEditAction.SetApplyAll -> reduce {
                state.copy(
                    yearMonth = if (action.applyAll) "ALL" else YearMonth.now().format(ymFormat),
                    applyAll = action.applyAll,
                )
            }
            is BudgetEditAction.SetAmount -> {
                val digits = action.value.filter { it.isDigit() }
                reduce { state.copy(amountText = digits) }
            }
            is BudgetEditAction.SetLedgerScope -> reduce { state.copy(ledgerScope = action.scope) }
            BudgetEditAction.Save -> {
                val s = state
                val amount = s.amountText.toLongOrNull() ?: 0L
                if (amount <= 0L) {
                    postSideEffect(BudgetEditEvent.Message(UiText.Res(R.string.budget_msg_enter_amount)))
                    return@intent
                }
                val ym = if (s.applyAll) "ALL" else s.yearMonth
                if (s.editingId == null) {
                    repo.add(s.categoryId, ym, amount, s.ledgerScope)
                } else {
                    val b = repo.findById(s.editingId) ?: return@intent
                    repo.update(b.copy(categoryId = s.categoryId, yearMonth = ym, amount = amount, ledgerScope = s.ledgerScope))
                }
                postSideEffect(BudgetEditEvent.Done)
            }
            BudgetEditAction.Delete -> {
                val id = state.editingId ?: return@intent
                repo.delete(id)
                postSideEffect(BudgetEditEvent.Done)
            }
        }
    }
}
