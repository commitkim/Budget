package com.geonwoo.budget.ui.account

import com.geonwoo.budget.data.local.entity.AccountEntity
import com.geonwoo.budget.data.local.entity.TransactionEntity
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.testutil.FakeAccountDao
import com.geonwoo.budget.testutil.FakeTransactionDao
import com.geonwoo.budget.testutil.fakeContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.orbitmvi.orbit.test.testWithInternalState
import java.time.YearMonth

class AccountListViewModelTest {

    @Test
    fun `groups active accounts and calculates cashAssets, cardDebt, and total`() = runTest {
        val now = YearMonth.now()
        val today = now.atDay(1)
        val txs = listOf(
            TransactionEntity(1L, TransactionType.INCOME, 50000L, null, 1L, null, null, today, null, "", 0L, 0L),
            TransactionEntity(2L, TransactionType.EXPENSE, 20000L, null, 2L, null, null, today, null, "", 0L, 0L),
        )
        val accounts = listOf(
            AccountEntity(1L, "은행", AccountType.BANK, 100000L, 0, "bank", 0, isArchived = false),
            AccountEntity(2L, "신용카드", AccountType.CARD, 0L, 0, "card", 1, isArchived = false),
            AccountEntity(3L, "숨김계좌", AccountType.CASH, 999999L, 0, "cash", 2, isArchived = true),
        )
        val vm = AccountListViewModel(
            accountRepo = AccountRepository(FakeAccountDao(accounts, MutableStateFlow(txs))),
            txRepo = TransactionRepository(FakeTransactionDao(txs, accounts = accounts), fakeContext()),
        )

        vm.testWithInternalState(this) {
            runOnCreate()
            val state = awaitInternalState()
            assertEquals(2, state.groups.size)
            assertEquals(150000L, state.cashAssets)
            assertEquals(20000L, state.cardDebt)
            assertEquals(130000L, state.total)
            assertEquals(50000L, state.monthIncome)
            assertEquals(20000L, state.monthExpense)

            containerHost.onAction(AccountListAction.PrevMonth)
            val prev = awaitInternalState()
            assertEquals(now.minusMonths(1), prev.yearMonth)
            cancelAndIgnoreRemainingItems()
        }
    }
}
