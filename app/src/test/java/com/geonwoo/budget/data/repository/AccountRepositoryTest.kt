package com.geonwoo.budget.data.repository

import com.geonwoo.budget.data.local.entity.AccountEntity
import com.geonwoo.budget.data.local.entity.TransactionEntity
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.testutil.FakeAccountDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class AccountRepositoryTest {

    @Test
    fun `add update delete and ordering work as expected`() = runTest {
        val dao = FakeAccountDao()
        val repo = AccountRepository(dao)

        val id1 = repo.add("현금", AccountType.CASH, 10000L, 0, "cash", LedgerScope.ALLOWANCE)
        val id2 = repo.add("생활비통장", AccountType.BANK, 50000L, 0, "bank", LedgerScope.LIVING)

        val a1 = repo.findById(id1)!!
        val a2 = repo.findById(id2)!!
        assertEquals(0, a1.sortOrder)
        assertEquals(1, a2.sortOrder)

        repo.swapOrder(a1, a2)
        assertEquals(1, repo.findById(id1)?.sortOrder)
        assertEquals(0, repo.findById(id2)?.sortOrder)

        repo.update(a1.copy(name = "지갑", sortOrder = 1))
        assertEquals("지갑", repo.findById(id1)?.name)

        repo.delete(id2)
        assertNull(repo.findById(id2))
    }

    @Test
    fun `observeWithBalances computes income expense and transfer`() = runTest {
        val txFlow = MutableStateFlow(
            listOf(
                TransactionEntity(1L, TransactionType.INCOME, 5000L, null, 1L, null, null, LocalDate.now(), null, "", 0L, 0L),
                TransactionEntity(2L, TransactionType.EXPENSE, 2000L, null, 1L, null, null, LocalDate.now(), null, "", 0L, 0L),
                TransactionEntity(3L, TransactionType.TRANSFER, 3000L, null, 1L, 2L, null, LocalDate.now(), null, "", 0L, 0L)
            )
        )
        val dao = FakeAccountDao(
            initial = listOf(
                AccountEntity(1L, "A", AccountType.BANK, 10000L, 0, "bank", 0, false),
                AccountEntity(2L, "B", AccountType.CASH, 1000L, 0, "cash", 1, false)
            ),
            txItems = txFlow
        )
        val repo = AccountRepository(dao)

        val balances = repo.observeWithBalances().first().associate { it.account.id to it.balance }
        assertEquals(10000L + 5000L - 2000L - 3000L, balances[1L])
        assertEquals(1000L + 3000L, balances[2L])
    }
}
