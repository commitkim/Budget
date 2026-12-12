package com.geonwoo.budget.ui.budget

import com.geonwoo.budget.R
import com.geonwoo.budget.data.local.entity.AccountEntity
import com.geonwoo.budget.data.local.entity.BudgetEntity
import com.geonwoo.budget.data.local.entity.CategoryEntity
import com.geonwoo.budget.data.local.entity.TransactionEntity
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.BudgetRepository
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.domain.state.LedgerFilter
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.testutil.FakeAccountDao
import com.geonwoo.budget.testutil.FakeBudgetDao
import com.geonwoo.budget.testutil.FakeCategoryDao
import com.geonwoo.budget.testutil.FakeTransactionDao
import com.geonwoo.budget.testutil.fakeContext
import com.geonwoo.budget.ui.util.UiText
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.orbitmvi.orbit.test.testWithInternalState
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class BudgetListViewModelTest {

    @Test
    fun `computes total budget, category rows, and copies from previous month`() = runTest {
        val nowYm = YearMonth.now()
        val prevYmStr = nowYm.minusMonths(1).format(DateTimeFormatter.ofPattern("yyyy-MM"))
        val nowYmStr = nowYm.format(DateTimeFormatter.ofPattern("yyyy-MM"))
        val today = nowYm.atDay(1)

        val categories = listOf(
            CategoryEntity(10L, "식비", TransactionType.EXPENSE, 0, "food", 0, true)
        )
        val accounts = listOf(
            AccountEntity(1L, "용돈", AccountType.CASH, 0L, 0, "cash", 0, false, LedgerScope.ALLOWANCE)
        )
        val txs = listOf(
            TransactionEntity(1L, TransactionType.EXPENSE, 30000L, 10L, 1L, null, null, today, null, "점심", 0L, 0L)
        )
        val budgets = listOf(
            BudgetEntity(1L, null, prevYmStr, 200000L, LedgerScope.ALLOWANCE),
            BudgetEntity(2L, 10L, nowYmStr, 100000L, LedgerScope.ALLOWANCE),
        )
        val ctx = fakeContext()
        val vm = BudgetListViewModel(
            budgetRepo = BudgetRepository(FakeBudgetDao(budgets), ctx),
            categoryRepo = CategoryRepository(FakeCategoryDao(categories)),
            txRepo = TransactionRepository(FakeTransactionDao(txs, categories, accounts), ctx),
            accountRepo = AccountRepository(FakeAccountDao(accounts)),
            ledgerScopeSelection = LedgerScopeSelection().apply { set(LedgerFilter.ALLOWANCE) },
        )

        vm.testWithInternalState(this) {
            runOnCreate()
            val state = awaitInternalState()
            assertEquals(1, state.rows.size)
            assertEquals(30000L, state.rows.single().spent)
            assertEquals(30000L, state.totalSpent)

            containerHost.onAction(BudgetListAction.CopyFromPreviousMonth)
            expectSideEffect(BudgetListEvent.ShowMessage(UiText.Res(R.string.budget_msg_copied, 1)))
            val afterCopy = awaitInternalState()
            assertEquals(200000L, afterCopy.totalBudget)
            cancelAndIgnoreRemainingItems()
        }
    }
}
