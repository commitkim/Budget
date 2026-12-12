package com.geonwoo.budget.data.repository

import com.geonwoo.budget.data.local.entity.BudgetEntity
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.testutil.FakeBudgetDao
import com.geonwoo.budget.testutil.fakeContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BudgetRepositoryTest {

    @Test
    fun `add update delete and copyFromMonth work without duplicating existing keys`() = runTest {
        val dao = FakeBudgetDao(
            listOf(
                BudgetEntity(1L, null, "2026-03", 500000L, LedgerScope.ALLOWANCE),
                BudgetEntity(2L, 10L, "2026-03", 150000L, LedgerScope.ALLOWANCE),
                BudgetEntity(3L, null, "2026-03", 800000L, LedgerScope.LIVING),
                BudgetEntity(4L, 10L, "2026-04", 200000L, LedgerScope.ALLOWANCE)
            )
        )
        val repo = BudgetRepository(dao, fakeContext())

        // Copy only ALLOWANCE budgets from 2026-03 to 2026-04 (categoryId 10 already exists in 2026-04)
        val copied = repo.copyFromMonth("2026-03", "2026-04", LedgerScope.ALLOWANCE)
        assertEquals(1, copied)

        val aprilBudgets = repo.observeForMonth("2026-04").first()
        assertEquals(2, aprilBudgets.size)
        assertEquals(200000L, aprilBudgets.first { it.categoryId == 10L }.amount)
        assertEquals(500000L, aprilBudgets.first { it.categoryId == null }.amount)

        val id = repo.add(20L, "2026-04", 100000L, LedgerScope.LIVING)
        val added = repo.findById(id)!!
        assertEquals(100000L, added.amount)

        repo.update(added.copy(amount = 120000L))
        assertEquals(120000L, repo.findById(id)?.amount)

        repo.delete(id)
        assertNull(repo.findById(id))
    }
}
