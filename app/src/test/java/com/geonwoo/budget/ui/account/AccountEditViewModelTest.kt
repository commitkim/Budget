package com.geonwoo.budget.ui.account

import androidx.lifecycle.SavedStateHandle
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.acc_msg_enter_name
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.state.LedgerFilter
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.testutil.FakeAccountDao
import com.geonwoo.budget.ui.util.UiText
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.orbitmvi.orbit.test.testWithInternalState

class AccountEditViewModelTest {

    @Test
    fun `blank name emits message without saving`() = runTest {
        val dao = FakeAccountDao()
        val vm = AccountEditViewModel(
            savedState = SavedStateHandle(),
            repo = AccountRepository(dao),
            ledgerScopeSelection = LedgerScopeSelection().apply { set(LedgerFilter.LIVING) },
        )

        vm.testWithInternalState(this) {
            assertEquals(LedgerScope.LIVING, containerHost.container.stateFlow.value.ledgerScope)
            containerHost.onAction(AccountEditAction.Save)
            expectSideEffect(AccountEditEvent.Message(UiText.Res(Res.string.acc_msg_enter_name)))
        }
        assertEquals(0, dao.count())
    }

    @Test
    fun `creates card account with billingDay and monthlyTarget`() = runTest {
        val dao = FakeAccountDao()
        val repo = AccountRepository(dao)
        val vm = AccountEditViewModel(
            savedState = SavedStateHandle(),
            repo = repo,
            ledgerScopeSelection = LedgerScopeSelection(),
        )

        vm.testWithInternalState(this) {
            containerHost.onAction(AccountEditAction.SetName("신용카드"))
            expectInternalState { copy(name = "신용카드") }

            containerHost.onAction(AccountEditAction.SetType(AccountType.CARD))
            expectInternalState { copy(type = AccountType.CARD) }

            containerHost.onAction(AccountEditAction.SetBillingDay("15"))
            expectInternalState { copy(billingDayText = "15") }

            containerHost.onAction(AccountEditAction.SetMonthlyTarget("500000"))
            expectInternalState { copy(monthlyTargetText = "500000") }

            containerHost.onAction(AccountEditAction.Save)
            expectSideEffect(AccountEditEvent.Done)
        }

        val saved = repo.findById(1L)!!
        assertEquals("신용카드", saved.name)
        assertEquals(AccountType.CARD, saved.type)
        assertEquals(15, saved.billingDay)
        assertEquals(500000L, saved.monthlyTarget)
    }

    @Test
    fun `edit mode loads existing account and deletes it`() = runTest {
        val dao = FakeAccountDao()
        val repo = AccountRepository(dao)
        val id = repo.add("지갑", AccountType.CASH, 20000L, 0, "cash")
        val vm = AccountEditViewModel(
            savedState = SavedStateHandle(mapOf("id" to id.toString())),
            repo = repo,
            ledgerScopeSelection = LedgerScopeSelection(),
        )

        vm.testWithInternalState(this) {
            runOnCreate()
            val loaded = awaitInternalState()
            assertEquals("지갑", loaded.name)
            assertEquals("20000", loaded.initialBalanceText)

            containerHost.onAction(AccountEditAction.Delete)
            expectSideEffect(AccountEditEvent.Done)
            cancelAndIgnoreRemainingItems()
        }
        assertNull(repo.findById(id))
    }
}
