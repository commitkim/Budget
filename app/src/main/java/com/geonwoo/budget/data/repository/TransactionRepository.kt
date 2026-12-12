package com.geonwoo.budget.data.repository

import android.content.Context
import com.geonwoo.budget.data.local.dao.AccountMonthTotal
import com.geonwoo.budget.data.local.dao.CategoryTotal
import com.geonwoo.budget.data.local.dao.DailyTotal
import com.geonwoo.budget.data.local.dao.TransactionDao
import com.geonwoo.budget.data.local.dao.TypeTotal
import com.geonwoo.budget.data.mapper.TransactionWithCategoryDomain
import com.geonwoo.budget.data.mapper.toDomain
import com.geonwoo.budget.data.mapper.toEntity
import com.geonwoo.budget.domain.model.Transaction
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.widget.SummaryWidget
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(
    private val dao: TransactionDao,
    @ApplicationContext private val context: Context,
) {
    fun observeBetween(start: LocalDate, end: LocalDate): Flow<List<TransactionWithCategoryDomain>> =
        dao.observeBetween(start, end).map { list -> list.map { it.toDomain() } }

    fun observeTotalsByType(start: LocalDate, end: LocalDate): Flow<List<TypeTotal>> =
        dao.observeTotalsByType(start, end)

    fun observeCategoryTotals(start: LocalDate, end: LocalDate): Flow<List<CategoryTotal>> =
        dao.observeCategoryTotals(start, end)

    fun observeDailyTotals(start: LocalDate, end: LocalDate): Flow<List<DailyTotal>> =
        dao.observeDailyTotals(start, end)

    fun observeAccountMonthTotals(start: LocalDate, end: LocalDate): Flow<List<AccountMonthTotal>> =
        dao.observeAccountMonthTotals(start, end)

    fun observeForAccount(
        accountId: Long,
        start: LocalDate,
        end: LocalDate
    ): Flow<List<TransactionWithCategoryDomain>> =
        dao.observeForAccount(accountId, start, end).map { list -> list.map { it.toDomain() } }

    fun search(query: String): Flow<List<TransactionWithCategoryDomain>> =
        dao.search(query).map { list -> list.map { it.toDomain() } }

    suspend fun findById(id: Long): TransactionWithCategoryDomain? =
        dao.findById(id)?.toDomain()

    suspend fun add(transaction: Transaction): Long {
        val now = System.currentTimeMillis()
        val id = dao.insert(transaction.copy(createdAt = now, updatedAt = now).toEntity())
        SummaryWidget.requestUpdate(context)
        return id
    }

    suspend fun update(transaction: Transaction) {
        val now = System.currentTimeMillis()
        dao.update(transaction.copy(updatedAt = now).toEntity())
        SummaryWidget.requestUpdate(context)
    }

    suspend fun delete(id: Long) {
        dao.delete(id)
        SummaryWidget.requestUpdate(context)
    }

    suspend fun addTransfer(
        amount: Long,
        fromAccountId: Long,
        toAccountId: Long,
        date: LocalDate,
        memo: String
    ): Long {
        val now = System.currentTimeMillis()
        val id = dao.insert(
            Transaction(
                id = 0L,
                type = TransactionType.TRANSFER,
                amount = amount,
                categoryId = null,
                accountId = fromAccountId,
                toAccountId = toAccountId,
                transferGroupId = null,
                date = date,
                time = null,
                memo = memo,
                createdAt = now,
                updatedAt = now
            ).toEntity()
        )
        SummaryWidget.requestUpdate(context)
        return id
    }

    suspend fun updateTransfer(
        id: Long,
        amount: Long,
        fromAccountId: Long,
        toAccountId: Long,
        date: LocalDate,
        memo: String
    ) {
        val existing = dao.findById(id)?.transaction ?: return
        update(
            existing.toDomain().copy(
                amount = amount,
                accountId = fromAccountId,
                toAccountId = toAccountId,
                date = date,
                memo = memo
            )
        )
    }
}
