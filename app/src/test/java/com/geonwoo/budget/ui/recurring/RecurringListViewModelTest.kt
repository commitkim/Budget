package com.geonwoo.budget.ui.recurring

import com.geonwoo.budget.data.local.entity.RecurringRuleEntity
import com.geonwoo.budget.data.repository.RecurringRepository
import com.geonwoo.budget.domain.model.Frequency
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.testutil.FakeRecurringRuleDao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.orbitmvi.orbit.test.testWithInternalState
import kotlinx.datetime.LocalDate

class RecurringListViewModelTest {

    @Test
    fun `toggle and delete update recurring rules`() = runTest {
        val dao = FakeRecurringRuleDao(
            listOf(
                RecurringRuleEntity(
                    id = 1L,
                    type = TransactionType.EXPENSE,
                    amount = 15000L,
                    categoryId = 1L,
                    accountId = 1L,
                    toAccountId = null,
                    memo = "통신비",
                    frequency = Frequency.MONTHLY,
                    intervalCount = 1,
                    dayOfMonthOrWeek = 15,
                    startDate = LocalDate(2026, 1, 15),
                    endDate = null,
                    nextDueDate = LocalDate(2026, 2, 15),
                    isActive = true,
                )
            )
        )
        val repo = RecurringRepository(dao)
        val vm = RecurringListViewModel(repo)

        vm.testWithInternalState(this) {
            runOnCreate()
            val loaded = awaitInternalState()
            assertEquals(1, loaded.items.size)

            containerHost.onAction(RecurringListAction.Toggle(loaded.items.single()))
            val toggled = awaitInternalState()
            assertFalse(toggled.items.single().isActive)

            containerHost.onAction(RecurringListAction.Delete(1L))
            val afterDelete = awaitInternalState()
            assertEquals(0, afterDelete.items.size)
            cancelAndIgnoreRemainingItems()
        }
        assertNull(repo.findById(1L))
    }
}
