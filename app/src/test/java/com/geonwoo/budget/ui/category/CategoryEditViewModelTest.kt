package com.geonwoo.budget.ui.category

import androidx.lifecycle.SavedStateHandle
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.cat_msg_enter_name
import com.geonwoo.budget.data.local.dao.CategoryDao
import com.geonwoo.budget.data.local.entity.CategoryEntity
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.ui.util.UiText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.orbitmvi.orbit.test.testWithInternalState

private class FakeCategoryDao(initial: List<CategoryEntity> = emptyList()) : CategoryDao {
    private val items = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeAll(): Flow<List<CategoryEntity>> = items

    override fun observeByType(type: TransactionType): Flow<List<CategoryEntity>> =
        items.map { list -> list.filter { it.type == type } }

    override suspend fun findById(id: Long): CategoryEntity? =
        items.value.firstOrNull { it.id == id }

    override suspend fun count(): Int = items.value.size

    override suspend fun insert(entity: CategoryEntity): Long {
        val assigned = if (entity.id == 0L) entity.copy(id = nextId++) else entity
        items.value = items.value + assigned
        return assigned.id
    }

    override suspend fun insertAll(entities: List<CategoryEntity>) {
        entities.forEach { insert(it) }
    }

    override suspend fun update(entity: CategoryEntity) {
        items.value = items.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun deleteIfNotDefault(id: Long): Int {
        val target = items.value.firstOrNull { it.id == id && !it.isDefault } ?: return 0
        items.value = items.value - target
        return 1
    }

    override suspend fun maxSortOrder(type: TransactionType): Int? =
        items.value.filter { it.type == type }.maxOfOrNull { it.sortOrder }

    override suspend fun deleteAll() {
        items.value = emptyList()
    }
}

class CategoryEditViewModelTest {

    @Test
    fun `blank name emits message event without saving`() = runTest {
        val dao = FakeCategoryDao()
        val vm = CategoryEditViewModel(
            savedState = SavedStateHandle(mapOf("type" to TransactionType.EXPENSE.name)),
            repo = CategoryRepository(dao),
        )

        vm.testWithInternalState(this) {
            containerHost.onAction(CategoryEditAction.Save)
            expectSideEffect(CategoryEditEvent.Message(UiText.Res(Res.string.cat_msg_enter_name)))
        }
        assertEquals(0, dao.count())
    }

    @Test
    fun `valid name updates state, saves category, and emits Done`() = runTest {
        val dao = FakeCategoryDao()
        val vm = CategoryEditViewModel(
            savedState = SavedStateHandle(mapOf("type" to TransactionType.EXPENSE.name)),
            repo = CategoryRepository(dao),
        )

        vm.testWithInternalState(this) {
            containerHost.onAction(CategoryEditAction.SetName("커피"))
            expectInternalState { copy(name = "커피") }

            containerHost.onAction(CategoryEditAction.Save)
            expectSideEffect(CategoryEditEvent.Done)
        }
        assertEquals(1, dao.count())
        assertEquals("커피", dao.findById(1L)?.name)
    }
}
