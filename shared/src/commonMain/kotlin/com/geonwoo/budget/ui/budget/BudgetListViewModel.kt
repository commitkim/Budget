package com.geonwoo.budget.ui.budget

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.budget_msg_copied
import budget.shared.generated.resources.budget_msg_nothing_to_copy
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.BudgetRepository
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.Budget
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.domain.state.LedgerFilter
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.ui.util.UiText
import com.geonwoo.budget.util.range
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import com.geonwoo.budget.util.YearMonth

data class BudgetRow(
    val budget: Budget,
    val category: Category?,
    val spent: Long,
)

@Immutable
data class BudgetListUiState(
    val yearMonth: YearMonth = YearMonth.now(),
    val ledgerFilter: LedgerFilter = LedgerFilter.ALLOWANCE,
    val showLivingTab: Boolean = false,
    val totalBudget: Long? = null,
    val totalSpent: Long = 0L,
    val rows: List<BudgetRow> = emptyList(),
)

sealed interface BudgetListAction {
    data class SetLedgerFilter(val filter: LedgerFilter) : BudgetListAction
    data object CopyFromPreviousMonth : BudgetListAction
    data object PrevMonth : BudgetListAction
    data object NextMonth : BudgetListAction
}

sealed interface BudgetListEvent {
    data class ShowMessage(val message: UiText) : BudgetListEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetListViewModel(
    private val budgetRepo: BudgetRepository,
    private val categoryRepo: CategoryRepository,
    private val txRepo: TransactionRepository,
    private val accountRepo: AccountRepository,
    private val ledgerScopeSelection: LedgerScopeSelection,
) : ViewModel(), OrbitContainerHost<BudgetListUiState, BudgetListUiState, BudgetListEvent> {

    private val yearMonthFlow = MutableStateFlow(YearMonth.now())

    override val container = orbitContainer<BudgetListUiState, BudgetListEvent>(BudgetListUiState()) {
        repeatOnSubscription {
            val budgetsFlow = yearMonthFlow.flatMapLatest { ym ->
                budgetRepo.observeForMonth(ym.formatIsoYm())
            }
            val txFlow = yearMonthFlow.flatMapLatest { ym ->
                val (start, end) = range(ym)
                txRepo.observeBetween(start, end)
            }
            combine(
                yearMonthFlow,
                combine(ledgerScopeSelection.flow, ledgerScopeSelection.livingTabEnabled) { f, s -> f to s },
                budgetsFlow,
                categoryRepo.observeAll(),
                combine(accountRepo.observeWithBalances(), txFlow) { a, t -> a to t },
            ) { ym, (filter, showLiving), budgets, categories, (accs, txs) ->
                val accScopeMap = accs.associate { it.account.id to it.account.ledgerScope }
                val catMap = categories.associateBy { it.id }

                val filteredTx = if (filter == LedgerFilter.ALL) {
                    txs
                } else {
                    txs.filter { item ->
                        val scope = item.transaction.accountId?.let { accScopeMap[it] } ?: LedgerScope.ALLOWANCE
                        filter.matches(scope)
                    }
                }
                val expenseTx = filteredTx.filter { it.transaction.type == TransactionType.EXPENSE }
                val totalSpent = expenseTx.sumOf { it.transaction.amount }
                val spentByCategory = expenseTx
                    .mapNotNull { t -> t.transaction.categoryId?.let { it to t.transaction.amount } }
                    .groupBy({ it.first }, { it.second })
                    .mapValues { (_, list) -> list.sum() }

                val filteredBudgets = budgets.filter { filter.matches(it.ledgerScope) }
                val totalBudget = filteredBudgets
                    .filter { it.categoryId == null }
                    .sumOf { it.amount }
                    .takeIf { it > 0L }

                val rows = filteredBudgets.map { b ->
                    val cat = b.categoryId?.let { catMap[it] }
                    val spent = if (b.categoryId == null) {
                        totalSpent
                    } else {
                        spentByCategory[b.categoryId] ?: 0L
                    }
                    BudgetRow(
                        budget = b,
                        category = cat,
                        spent = spent,
                    )
                }

                BudgetListUiState(
                    yearMonth = ym,
                    ledgerFilter = filter,
                    showLivingTab = showLiving,
                    totalBudget = totalBudget,
                    totalSpent = totalSpent,
                    rows = rows,
                )
            }.collect { uiState ->
                reduce { uiState }
            }
        }
    }

    fun onAction(action: BudgetListAction) = intent {
        when (action) {
            is BudgetListAction.SetLedgerFilter -> ledgerScopeSelection.set(action.filter)
            BudgetListAction.CopyFromPreviousMonth -> {
                val currentYm = yearMonthFlow.value
                val prevYm = currentYm.minusMonths(1)
                val filter = ledgerScopeSelection.flow.value
                val scope = if (filter == LedgerFilter.ALL) null else filter.toScopeOrDefault()
                val count = budgetRepo.copyFromMonth(
                    sourceYm = prevYm.formatIsoYm(),
                    targetYm = currentYm.formatIsoYm(),
                    scope = scope,
                )
                postSideEffect(
                    BudgetListEvent.ShowMessage(
                        if (count > 0) UiText.Res(Res.string.budget_msg_copied, count)
                        else UiText.Res(Res.string.budget_msg_nothing_to_copy)
                    )
                )
            }
            BudgetListAction.PrevMonth -> yearMonthFlow.value = yearMonthFlow.value.minusMonths(1L)
            BudgetListAction.NextMonth -> yearMonthFlow.value = yearMonthFlow.value.plusMonths(1L)
        }
    }
}
