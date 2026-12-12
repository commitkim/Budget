package com.geonwoo.budget.ui.search

import com.geonwoo.budget.data.local.entity.TransactionEntity
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.testutil.FakeTransactionDao
import com.geonwoo.budget.testutil.fakeContext
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.orbitmvi.orbit.test.testWithInternalState
import java.time.LocalDate

class SearchViewModelTest {

    @Test
    fun `setQuery debounces and returns matching transactions`() = runTest {
        val dao = FakeTransactionDao(
            initial = listOf(
                TransactionEntity(1L, TransactionType.EXPENSE, 4500L, null, 1L, null, null, LocalDate.of(2026, 4, 1), null, "스타벅스 아메리카노", 0L, 0L),
                TransactionEntity(2L, TransactionType.EXPENSE, 9000L, null, 1L, null, null, LocalDate.of(2026, 4, 2), null, "김밥천국", 0L, 0L),
            )
        )
        val vm = SearchViewModel(TransactionRepository(dao, fakeContext()))

        vm.testWithInternalState(this) {
            runOnCreate()
            containerHost.onAction(SearchAction.SetQuery("스타벅스"))
            expectInternalState { copy(query = "스타벅스") }

            advanceTimeBy(250L)
            val resultState = awaitInternalState()
            assertEquals(1, resultState.results.size)
            assertEquals("스타벅스 아메리카노", resultState.results.single().transaction.memo)
            cancelAndIgnoreRemainingItems()
        }
    }
}
