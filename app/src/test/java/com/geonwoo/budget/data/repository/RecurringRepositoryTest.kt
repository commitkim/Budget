package com.geonwoo.budget.data.repository

import com.geonwoo.budget.domain.model.Frequency
import com.geonwoo.budget.domain.model.RecurringRule
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.testutil.FakeRecurringRuleDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RecurringRepositoryTest {

    private fun sampleRule(
        id: Long = 0L,
        frequency: Frequency = Frequency.MONTHLY,
        intervalCount: Int = 1,
        dayOfMonthOrWeek: Int? = null,
        nextDueDate: LocalDate = LocalDate.of(2026, 1, 31)
    ) = RecurringRule(
        id = id,
        type = TransactionType.EXPENSE,
        amount = 10000L,
        categoryId = 1L,
        accountId = 1L,
        toAccountId = null,
        memo = "구독",
        frequency = frequency,
        intervalCount = intervalCount,
        dayOfMonthOrWeek = dayOfMonthOrWeek,
        startDate = nextDueDate,
        endDate = null,
        nextDueDate = nextDueDate,
        isActive = true
    )

    @Test
    fun `nextDueDate handles daily weekly monthly end-of-month clamping and yearly`() {
        val repo = RecurringRepository(FakeRecurringRuleDao())

        assertEquals(
            LocalDate.of(2026, 2, 2),
            repo.nextDueDate(sampleRule(frequency = Frequency.DAILY, intervalCount = 2))
        )
        assertEquals(
            LocalDate.of(2026, 2, 7),
            repo.nextDueDate(sampleRule(frequency = Frequency.WEEKLY, intervalCount = 1))
        )
        assertEquals(
            LocalDate.of(2026, 2, 28),
            repo.nextDueDate(sampleRule(frequency = Frequency.MONTHLY, dayOfMonthOrWeek = 31))
        )
        assertEquals(
            LocalDate.of(2027, 1, 31),
            repo.nextDueDate(sampleRule(frequency = Frequency.YEARLY, intervalCount = 1))
        )
    }

    @Test
    fun `upsert findDue and delete work as expected`() = runTest {
        val repo = RecurringRepository(FakeRecurringRuleDao())
        val id = repo.upsert(sampleRule())
        assertEquals(1, repo.observeAll().first().size)

        val existing = repo.findById(id)!!
        repo.upsert(existing.copy(memo = "수정됨"))
        assertEquals("수정됨", repo.findById(id)?.memo)

        assertEquals(1, repo.findDue(LocalDate.of(2026, 1, 31)).size)
        assertEquals(0, repo.findDue(LocalDate.of(2026, 1, 30)).size)

        repo.delete(id)
        assertNull(repo.findById(id))
    }
}
