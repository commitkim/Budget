package com.geonwoo.budget.data.repository

import com.geonwoo.budget.data.local.Seed
import com.geonwoo.budget.data.local.entity.CategoryEntity
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.testutil.FakeCategoryDao
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryRepositoryTest {

    @Test
    fun `add assigns incremental sortOrder per type`() = runTest {
        val repo = CategoryRepository(FakeCategoryDao())
        val id1 = repo.add("식비", TransactionType.EXPENSE, 0xFF0000, "food")
        val id2 = repo.add("교통", TransactionType.EXPENSE, 0x00FF00, "car")
        val id3 = repo.add("월급", TransactionType.INCOME, 0x0000FF, "work")

        assertEquals(0, repo.findById(id1)?.sortOrder)
        assertEquals(1, repo.findById(id2)?.sortOrder)
        assertEquals(0, repo.findById(id3)?.sortOrder)
    }

    @Test
    fun `delete removes custom category but protects default category`() = runTest {
        val dao = FakeCategoryDao(
            listOf(
                CategoryEntity(1L, "기본", TransactionType.EXPENSE, 0, "tag", 0, isDefault = true),
                CategoryEntity(2L, "커스텀", TransactionType.EXPENSE, 0, "tag", 1, isDefault = false)
            )
        )
        val repo = CategoryRepository(dao)

        assertEquals(0, repo.delete(1L))
        assertEquals("기본", repo.findById(1L)?.name)

        assertEquals(1, repo.delete(2L))
        assertNull(repo.findById(2L))
    }

    @Test
    fun `swapOrder and updateOrder update sortOrder`() = runTest {
        val repo = CategoryRepository(FakeCategoryDao())
        val id1 = repo.add("A", TransactionType.EXPENSE, 0, "a")
        val id2 = repo.add("B", TransactionType.EXPENSE, 0, "b")
        val c1 = repo.findById(id1)!!
        val c2 = repo.findById(id2)!!

        repo.swapOrder(c1, c2)
        assertEquals(1, repo.findById(id1)?.sortOrder)
        assertEquals(0, repo.findById(id2)?.sortOrder)

        val current = repo.observeByType(TransactionType.EXPENSE).first()
        repo.updateOrder(current.reversed())
        assertEquals(0, repo.findById(id1)?.sortOrder)
        assertEquals(1, repo.findById(id2)?.sortOrder)
    }

    @Test
    fun `importMissingDefaults adds only missing seed categories`() = runTest {
        mockkStatic(android.graphics.Color::class)
        every { android.graphics.Color.argb(any<Int>(), any<Int>(), any<Int>(), any<Int>()) } returns 0
        try {
            val seed = Seed.defaultCategories()
            val firstSeed = seed.first()
            val repo = CategoryRepository(FakeCategoryDao(listOf(firstSeed.copy(id = 1L))))

            val added = repo.importMissingDefaults()
            assertEquals(seed.size - 1, added)
            assertTrue(repo.observeAll().first().size == seed.size)

            // Second call adds 0
            assertEquals(0, repo.importMissingDefaults())
        } finally {
            unmockkStatic(android.graphics.Color::class)
        }
    }
}
