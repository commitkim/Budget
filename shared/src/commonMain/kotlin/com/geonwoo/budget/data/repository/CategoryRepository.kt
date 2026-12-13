package com.geonwoo.budget.data.repository

import com.geonwoo.budget.data.local.Seed
import com.geonwoo.budget.data.local.dao.CategoryDao
import com.geonwoo.budget.data.local.entity.CategoryEntity
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class CategoryRepository(
    private val dao: CategoryDao
) {
    fun observeAll(): Flow<List<Category>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeByType(type: TransactionType): Flow<List<Category>> =
        dao.observeByType(type).map { list -> list.map { it.toDomain() } }

    suspend fun findById(id: Long): Category? = dao.findById(id)?.toDomain()

    suspend fun add(
        name: String,
        type: TransactionType,
        colorArgb: Int,
        iconKey: String
    ): Long {
        val nextOrder = (dao.maxSortOrder(type) ?: -1) + 1
        val entity = Category(
            id = 0L,
            name = name,
            type = type,
            colorArgb = colorArgb,
            iconKey = iconKey,
            sortOrder = nextOrder,
            isDefault = false
        ).toEntity()
        return dao.insert(entity)
    }

    suspend fun update(category: Category) {
        dao.update(category.toEntity())
    }

    suspend fun delete(id: Long): Int = dao.deleteIfNotDefault(id)

    suspend fun swapOrder(first: Category, second: Category) {
        dao.update(first.copy(sortOrder = second.sortOrder).toEntity())
        dao.update(second.copy(sortOrder = first.sortOrder).toEntity())
    }

    suspend fun updateOrder(ordered: List<Category>) {
        ordered.forEachIndexed { index, category ->
            if (category.sortOrder != index) {
                dao.update(category.copy(sortOrder = index).toEntity())
            }
        }
    }

    suspend fun importMissingDefaults(): Int {
        val existing = dao.observeAll().first()
        val existingKeys = existing.map { it.type to it.name }.toSet()
        val defaults = Seed.defaultCategories().filter { (it.type to it.name) !in existingKeys }
        if (defaults.isEmpty()) return 0

        var nextExpenseOrder = (dao.maxSortOrder(TransactionType.EXPENSE) ?: -1) + 1
        var nextIncomeOrder = (dao.maxSortOrder(TransactionType.INCOME) ?: -1) + 1
        defaults.forEach { entity ->
            val order = if (entity.type == TransactionType.EXPENSE) nextExpenseOrder++ else nextIncomeOrder++
            dao.insert(entity.copy(sortOrder = order))
        }
        return defaults.size
    }
}

private fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    type = type,
    colorArgb = colorArgb,
    iconKey = iconKey,
    sortOrder = sortOrder,
    isDefault = isDefault
)

private fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    type = type,
    colorArgb = colorArgb,
    iconKey = iconKey,
    sortOrder = sortOrder,
    isDefault = isDefault
)
