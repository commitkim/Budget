package com.geonwoo.budget.domain.usecase

import com.geonwoo.budget.data.local.entity.RecurringRuleEntity
import com.geonwoo.budget.data.repository.RecurringRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.Frequency
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.testutil.FakeRecurringRuleDao
import com.geonwoo.budget.testutil.FakeTransactionDao
import com.geonwoo.budget.testutil.fakeContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ApplyRecurringUseCaseTest {

    @Test
    fun `applies missed monthly occurrences until today and deactivates past endDate`() = runTest {
        val ruleDao = FakeRecurringRuleDao(
            listOf(
                RecurringRuleEntity(
                    id = 1L,
                    type = TransactionType.EXPENSE,
                    amount = 10000L,
                    categoryId = 2L,
                    accountId = 1L,
                    toAccountId = null,
                    memo = "넷플릭스",
                    frequency = Frequency.MONTHLY,
                    intervalCount = 1,
                    dayOfMonthOrWeek = 1,
                    startDate = LocalDate.of(2026, 1, 1),
                    endDate = LocalDate.of(2026, 3, 1),
                    nextDueDate = LocalDate.of(2026, 1, 1),
                    isActive = true
                )
            )
        )
        val txDao = FakeTransactionDao()
        val recurringRepo = RecurringRepository(ruleDao)
        val txRepo = TransactionRepository(txDao, fakeContext())
        val useCase = ApplyRecurringUseCase(recurringRepo, txRepo)

        val count = useCase(today = LocalDate.of(2026, 3, 15))
        assertEquals(3, count)

        val txs = txRepo.observeBetween(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)).first()
        assertEquals(3, txs.size)

        val updatedRule = recurringRepo.findById(1L)!!
        assertEquals(LocalDate.of(2026, 4, 1), updatedRule.nextDueDate)
        assertFalse(updatedRule.isActive)
    }

    @Test
    fun `applies transfer recurring rule`() = runTest {
        val ruleDao = FakeRecurringRuleDao(
            listOf(
                RecurringRuleEntity(
                    id = 2L,
                    type = TransactionType.TRANSFER,
                    amount = 300000L,
                    categoryId = null,
                    accountId = 1L,
                    toAccountId = 2L,
                    memo = "적금",
                    frequency = Frequency.MONTHLY,
                    intervalCount = 1,
                    dayOfMonthOrWeek = 10,
                    startDate = LocalDate.of(2026, 5, 10),
                    endDate = null,
                    nextDueDate = LocalDate.of(2026, 5, 10),
                    isActive = true
                )
            )
        )
        val txDao = FakeTransactionDao()
        val recurringRepo = RecurringRepository(ruleDao)
        val txRepo = TransactionRepository(txDao, fakeContext())
        val useCase = ApplyRecurringUseCase(recurringRepo, txRepo)

        val count = useCase(today = LocalDate.of(2026, 5, 10))
        assertEquals(1, count)

        val tx = txDao.items.value.single()
        assertEquals(TransactionType.TRANSFER, tx.type)
        assertEquals(1L, tx.accountId)
        assertEquals(2L, tx.toAccountId)

        val updatedRule = recurringRepo.findById(2L)!!
        assertEquals(LocalDate.of(2026, 6, 10), updatedRule.nextDueDate)
        assertTrue(updatedRule.isActive)
    }
}
