package com.geonwoo.budget.data.repository

import android.content.Context
import com.geonwoo.budget.data.local.dao.BudgetDao
import com.geonwoo.budget.data.local.entity.BudgetEntity
import com.geonwoo.budget.domain.model.Budget
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.widget.SummaryWidget
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BudgetRepository @Inject constructor(
    private val dao: BudgetDao,
    @ApplicationContext private val context: Context,
) {
    fun observeAll(): Flow<List<Budget>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeForMonth(ym: String): Flow<List<Budget>> =
        dao.observeForMonth(ym).map { list -> list.map { it.toDomain() } }

    suspend fun findById(id: Long): Budget? = dao.findById(id)?.toDomain()

    suspend fun add(
        categoryId: Long?,
        yearMonth: String,
        amount: Long,
        ledgerScope: LedgerScope = LedgerScope.ALLOWANCE
    ): Long {
        val id = dao.insert(
            BudgetEntity(
                id = 0L,
                categoryId = categoryId,
                yearMonth = yearMonth,
                amount = amount,
                ledgerScope = ledgerScope
            )
        )
        SummaryWidget.requestUpdate(context)
        return id
    }

    suspend fun update(budget: Budget) {
        dao.update(budget.toEntity())
        SummaryWidget.requestUpdate(context)
    }

    suspend fun delete(id: Long) {
        dao.delete(id)
        SummaryWidget.requestUpdate(context)
    }

    suspend fun copyFromMonth(
        sourceYm: String,
        targetYm: String,
        scope: LedgerScope? = null
    ): Int {
        val prev = dao.observeForMonth(sourceYm).first()
            .filter { scope == null || it.ledgerScope == scope }
        if (prev.isEmpty()) return 0
        val existing = dao.observeForMonth(targetYm).first()
            .filter { scope == null || it.ledgerScope == scope }
        val existingKeys = existing.map { it.categoryId to it.ledgerScope }.toSet()
        var copied = 0
        prev.forEach { b ->
            if ((b.categoryId to b.ledgerScope) !in existingKeys) {
                dao.insert(
                    BudgetEntity(
                        id = 0L,
                        categoryId = b.categoryId,
                        yearMonth = targetYm,
                        amount = b.amount,
                        ledgerScope = b.ledgerScope
                    )
                )
                copied++
            }
        }
        return copied
    }
}

private fun BudgetEntity.toDomain(): Budget = Budget(
    id = id,
    categoryId = categoryId,
    yearMonth = yearMonth,
    amount = amount,
    ledgerScope = ledgerScope
)

private fun Budget.toEntity(): BudgetEntity = BudgetEntity(
    id = id,
    categoryId = categoryId,
    yearMonth = yearMonth,
    amount = amount,
    ledgerScope = ledgerScope
)
