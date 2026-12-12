package com.geonwoo.budget.ui.home

import com.geonwoo.budget.data.local.entity.AccountEntity
import com.geonwoo.budget.data.local.entity.BudgetEntity
import com.geonwoo.budget.data.local.entity.TransactionEntity
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.BudgetRepository
import com.geonwoo.budget.data.repository.RecurringRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.domain.state.LedgerFilter
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.domain.state.MonthSelection
import com.geonwoo.budget.testutil.FakeAccountDao
import com.geonwoo.budget.testutil.FakeBudgetDao
import com.geonwoo.budget.testutil.FakeRecurringRuleDao
import com.geonwoo.budget.testutil.FakeTransactionDao
import com.geonwoo.budget.testutil.fakeContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.orbitmvi.orbit.test.testWithInternalState
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class HomeViewModelTest {

    @Test
    fun `filters transactions by ledger scope and computes living pace`() = runTest {
        val today = LocalDate.now()
        val ym = YearMonth.from(today)
        val ymStr = ym.format(DateTimeFormatter.ofPattern("yyyy-MM"))

        val accounts = listOf(
            AccountEntity(1L, "용돈통장", AccountType.BANK, 0L, 0, "bank", 0, false, LedgerScope.ALLOWANCE),
            AccountEntity(2L, "생활비통장", AccountType.BANK, 0L, 0, "bank", 1, false, LedgerScope.LIVING),
        )
        val txs = listOf(
            TransactionEntity(1L, TransactionType.INCOME, 100000L, null, 1L, null, null, today, null, "용돈입금", 0L, 0L),
            TransactionEntity(2L, TransactionType.EXPENSE, 25000L, null, 1L, null, null, today, null, "간식", 0L, 0L),
            TransactionEntity(3L, TransactionType.EXPENSE, 60000L, null, 2L, null, null, today, null, "마트", 0L, 0L),
        )
        val txFlow = MutableStateFlow(txs)
        val ctx = fakeContext()

        val vm = HomeViewModel(
            repo = TransactionRepository(FakeTransactionDao(txs, accounts = accounts), ctx),
            accountRepo = AccountRepository(FakeAccountDao(accounts, txFlow)),
            budgetRepo = BudgetRepository(
                FakeBudgetDao(listOf(BudgetEntity(1L, null, ymStr, 600000L, LedgerScope.LIVING))),
                ctx
            ),
            recurringRepo = RecurringRepository(FakeRecurringRuleDao()),
            monthSelection = MonthSelection().apply { set(ym) },
            ledgerScopeSelection = LedgerScopeSelection().apply { set(LedgerFilter.ALLOWANCE) },
        )

        vm.testWithInternalState(this) {
            runOnCreate()
            val allowanceState = awaitInternalState()
            assertEquals(100000L, allowanceState.income)
            assertEquals(25000L, allowanceState.expense)
            assertEquals(2, allowanceState.transactions.size)
            assertNull(allowanceState.livingPace)

            containerHost.onAction(HomeAction.SetLedgerFilter(LedgerFilter.LIVING))
            val livingState = awaitInternalState()
            assertEquals(0L, livingState.income)
            assertEquals(60000L, livingState.expense)
            assertEquals(1, livingState.transactions.size)
            assertNotNull(livingState.livingPace)
            assertEquals(600000L, livingState.livingPace?.budgetAmount)
            assertEquals(60000L, livingState.livingPace?.monthSpent)

            containerHost.onAction(HomeAction.PrevMonth)
            val prevState = awaitInternalState()
            assertEquals(ym.minusMonths(1), prevState.yearMonth)
            cancelAndIgnoreRemainingItems()
        }
    }
}
