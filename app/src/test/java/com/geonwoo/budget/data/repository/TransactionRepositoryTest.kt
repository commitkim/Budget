package com.geonwoo.budget.data.repository

import com.geonwoo.budget.domain.model.Transaction
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.testutil.FakeTransactionDao
import com.geonwoo.budget.testutil.fakeContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class TransactionRepositoryTest {

    @Test
    fun `add update search and delete transaction`() = runTest {
        val dao = FakeTransactionDao()
        val repo = TransactionRepository(dao, fakeContext())
        val today = LocalDate.of(2026, 5, 10)

        val id = repo.add(
            Transaction(
                id = 0L,
                type = TransactionType.EXPENSE,
                amount = 15000L,
                categoryId = 1L,
                accountId = 1L,
                toAccountId = null,
                transferGroupId = null,
                date = today,
                time = null,
                memo = "점심",
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        val loaded = repo.findById(id)!!
        assertEquals(15000L, loaded.transaction.amount)

        repo.update(loaded.transaction.copy(memo = "저녁"))
        assertEquals("저녁", repo.search("저녁").first().single().transaction.memo)

        repo.delete(id)
        assertNull(repo.findById(id))
    }

    @Test
    fun `addTransfer and updateTransfer manage transfer transactions`() = runTest {
        val dao = FakeTransactionDao()
        val repo = TransactionRepository(dao, fakeContext())
        val date = LocalDate.of(2026, 5, 11)

        val id = repo.addTransfer(50000L, fromAccountId = 1L, toAccountId = 2L, date = date, memo = "이체")
        val created = repo.findById(id)!!.transaction
        assertEquals(TransactionType.TRANSFER, created.type)
        assertEquals(1L, created.accountId)
        assertEquals(2L, created.toAccountId)

        repo.updateTransfer(id, 60000L, fromAccountId = 2L, toAccountId = 1L, date = date, memo = "역이체")
        val updated = repo.findById(id)!!.transaction
        assertEquals(60000L, updated.amount)
        assertEquals(2L, updated.accountId)
        assertEquals(1L, updated.toAccountId)
        assertEquals("역이체", updated.memo)
    }
}
