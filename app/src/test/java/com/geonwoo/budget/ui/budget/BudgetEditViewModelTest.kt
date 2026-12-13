package com.geonwoo.budget.ui.budget

import androidx.lifecycle.SavedStateHandle
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.budget_msg_enter_amount
import com.geonwoo.budget.data.repository.BudgetRepository
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.testutil.FakeBudgetDao
import com.geonwoo.budget.testutil.FakeCategoryDao
import com.geonwoo.budget.testutil.fakeContext
import com.geonwoo.budget.ui.util.UiText
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.orbitmvi.orbit.test.testWithInternalState

class BudgetEditViewModelTest {

    @Test
    fun `zero or blank amount emits validation message`() = runTest {
        val budgetDao = FakeBudgetDao()
        val vm = BudgetEditViewModel(
            savedState = SavedStateHandle(),
            repo = BudgetRepository(budgetDao),
            categoryRepo = CategoryRepository(FakeCategoryDao()),
            ledgerScopeSelection = LedgerScopeSelection(),
        )

        vm.testWithInternalState(this) {
            containerHost.onAction(BudgetEditAction.Save)
            expectSideEffect(BudgetEditEvent.Message(UiText.Res(Res.string.budget_msg_enter_amount)))
        }
    }

    @Test
    fun `valid amount saves recurring ALL budget and supports delete`() = runTest {
        val budgetDao = FakeBudgetDao()
        val repo = BudgetRepository(budgetDao)
        val vm = BudgetEditViewModel(
            savedState = SavedStateHandle(),
            repo = repo,
            categoryRepo = CategoryRepository(FakeCategoryDao()),
            ledgerScopeSelection = LedgerScopeSelection(),
        )

        vm.testWithInternalState(this) {
            containerHost.onAction(BudgetEditAction.SetAmount("300000"))
            expectInternalState { copy(amountText = "300000") }

            containerHost.onAction(BudgetEditAction.SetApplyAll(false))
            expectInternalState { copy(yearMonth = java.time.YearMonth.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")), applyAll = false) }

            containerHost.onAction(BudgetEditAction.SetApplyAll(true))
            expectInternalState { copy(yearMonth = "ALL", applyAll = true) }

            containerHost.onAction(BudgetEditAction.SetLedgerScope(LedgerScope.LIVING))
            expectInternalState { copy(ledgerScope = LedgerScope.LIVING) }

            containerHost.onAction(BudgetEditAction.Save)
            expectSideEffect(BudgetEditEvent.Done)
        }

        val saved = repo.findById(1L)!!
        assertEquals("ALL", saved.yearMonth)
        assertEquals(300000L, saved.amount)
        assertEquals(LedgerScope.LIVING, saved.ledgerScope)

        val editVm = BudgetEditViewModel(
            savedState = SavedStateHandle(mapOf("id" to "1")),
            repo = repo,
            categoryRepo = CategoryRepository(FakeCategoryDao()),
            ledgerScopeSelection = LedgerScopeSelection(),
        )
        editVm.testWithInternalState(this) {
            runOnCreate()
            val loaded = awaitInternalState()
            assertEquals("300000", loaded.amountText)
            assertEquals(true, loaded.canDelete)

            containerHost.onAction(BudgetEditAction.Delete)
            expectSideEffect(BudgetEditEvent.Done)
            cancelAndIgnoreRemainingItems()
        }
        assertNull(repo.findById(1L))
    }
}
