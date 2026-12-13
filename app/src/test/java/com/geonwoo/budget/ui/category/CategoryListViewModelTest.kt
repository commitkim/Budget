package com.geonwoo.budget.ui.category

import budget.shared.generated.resources.Res
import budget.shared.generated.resources.cat_msg_cannot_delete_default
import com.geonwoo.budget.data.local.entity.CategoryEntity
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.testutil.FakeCategoryDao
import com.geonwoo.budget.ui.util.UiText
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.orbitmvi.orbit.test.testWithInternalState

class CategoryListViewModelTest {

    @Test
    fun `delete protects default category and deletes custom category`() = runTest {
        val dao = FakeCategoryDao(
            listOf(
                CategoryEntity(1L, "기본", TransactionType.EXPENSE, 0, "tag", 0, isDefault = true),
                CategoryEntity(2L, "커스텀", TransactionType.EXPENSE, 0, "tag", 1, isDefault = false),
            )
        )
        val repo = CategoryRepository(dao)
        val vm = CategoryListViewModel(repo)

        vm.testWithInternalState(this) {
            runOnCreate()
            val loaded = awaitInternalState()
            assertEquals(2, loaded.categories.size)

            containerHost.onAction(CategoryListAction.Delete(loaded.categories[0]))
            expectSideEffect(CategoryListEvent.Message(UiText.Res(Res.string.cat_msg_cannot_delete_default)))

            containerHost.onAction(CategoryListAction.Delete(loaded.categories[1]))
            val afterDelete = awaitInternalState()
            assertEquals(1, afterDelete.categories.size)
            cancelAndIgnoreRemainingItems()
        }
        assertNull(repo.findById(2L))
    }

    @Test
    fun `move swaps sort order of adjacent categories`() = runTest {
        val dao = FakeCategoryDao(
            listOf(
                CategoryEntity(1L, "A", TransactionType.EXPENSE, 0, "a", 0, false),
                CategoryEntity(2L, "B", TransactionType.EXPENSE, 0, "b", 1, false),
            )
        )
        val repo = CategoryRepository(dao)
        val vm = CategoryListViewModel(repo)

        vm.testWithInternalState(this) {
            runOnCreate()
            val loaded = awaitInternalState()
            containerHost.onAction(CategoryListAction.Move(loaded.categories, index = 0, delta = 1))
            awaitInternalState()
            cancelAndIgnoreRemainingItems()
        }
        assertEquals(1, repo.findById(1L)?.sortOrder)
        assertEquals(0, repo.findById(2L)?.sortOrder)
    }
}
