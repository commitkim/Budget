package com.geonwoo.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.geonwoo.budget.data.local.entity.AccountEntity
import com.geonwoo.budget.data.local.entity.CategoryEntity
import com.geonwoo.budget.data.local.entity.TransactionEntity
import com.geonwoo.budget.domain.model.TransactionType
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.flow.Flow

data class TransactionWithCategory(
    @Embedded
    val transaction: TransactionEntity,
    @Embedded(prefix = "cat_")
    val category: CategoryEntity?,
    @Embedded(prefix = "acc_")
    val account: AccountEntity?,
    @Embedded(prefix = "to_")
    val toAccount: AccountEntity?
)

data class TypeTotal(
    val type: TransactionType,
    val total: Long
)

data class CategoryTotal(
    val categoryId: Long?,
    val categoryName: String?,
    val colorArgb: Int?,
    val iconKey: String?,
    val type: TransactionType,
    val total: Long,
    val count: Int
)

data class AccountMonthTotal(
    val accountId: Long,
    val type: TransactionType,
    val total: Long
)

data class DailyTotal(
    val date: LocalDate,
    val type: TransactionType,
    val total: Long
)

@Dao
interface TransactionDao {
    @Query(
        """
        SELECT t.*, 
               c.id AS cat_id, c.name AS cat_name, c.type AS cat_type,
               c.colorArgb AS cat_colorArgb, c.iconKey AS cat_iconKey,
               c.sortOrder AS cat_sortOrder, c.isDefault AS cat_isDefault,
               a.id AS acc_id, a.name AS acc_name, a.type AS acc_type,
               a.initialBalance AS acc_initialBalance, a.colorArgb AS acc_colorArgb,
               a.iconKey AS acc_iconKey, a.sortOrder AS acc_sortOrder,
               a.isArchived AS acc_isArchived,
               a.ledgerScope AS acc_ledgerScope, a.billingDay AS acc_billingDay,
               a.monthlyTarget AS acc_monthlyTarget, a.linkedAccountId AS acc_linkedAccountId,
               b.id AS to_id, b.name AS to_name, b.type AS to_type,
               b.initialBalance AS to_initialBalance, b.colorArgb AS to_colorArgb,
               b.iconKey AS to_iconKey, b.sortOrder AS to_sortOrder,
               b.isArchived AS to_isArchived,
               b.ledgerScope AS to_ledgerScope, b.billingDay AS to_billingDay,
               b.monthlyTarget AS to_monthlyTarget, b.linkedAccountId AS to_linkedAccountId
        FROM transactions t
        LEFT JOIN categories c ON c.id = t.categoryId
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts b ON b.id = t.toAccountId
        WHERE t.date BETWEEN :start AND :end
        ORDER BY t.date DESC, t.time DESC, t.id DESC
        """
    )
    fun observeBetween(start: LocalDate, end: LocalDate): Flow<List<TransactionWithCategory>>

    @Query(
        """
        SELECT t.*, 
               c.id AS cat_id, c.name AS cat_name, c.type AS cat_type,
               c.colorArgb AS cat_colorArgb, c.iconKey AS cat_iconKey,
               c.sortOrder AS cat_sortOrder, c.isDefault AS cat_isDefault,
               a.id AS acc_id, a.name AS acc_name, a.type AS acc_type,
               a.initialBalance AS acc_initialBalance, a.colorArgb AS acc_colorArgb,
               a.iconKey AS acc_iconKey, a.sortOrder AS acc_sortOrder,
               a.isArchived AS acc_isArchived,
               a.ledgerScope AS acc_ledgerScope, a.billingDay AS acc_billingDay,
               a.monthlyTarget AS acc_monthlyTarget, a.linkedAccountId AS acc_linkedAccountId,
               b.id AS to_id, b.name AS to_name, b.type AS to_type,
               b.initialBalance AS to_initialBalance, b.colorArgb AS to_colorArgb,
               b.iconKey AS to_iconKey, b.sortOrder AS to_sortOrder,
               b.isArchived AS to_isArchived,
               b.ledgerScope AS to_ledgerScope, b.billingDay AS to_billingDay,
               b.monthlyTarget AS to_monthlyTarget, b.linkedAccountId AS to_linkedAccountId
        FROM transactions t
        LEFT JOIN categories c ON c.id = t.categoryId
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts b ON b.id = t.toAccountId
        WHERE t.id = :id
        """
    )
    suspend fun findById(id: Long): TransactionWithCategory?

    @Query(
        """
        SELECT type, COALESCE(SUM(amount), 0) AS total
        FROM transactions
        WHERE date BETWEEN :start AND :end
        GROUP BY type
        """
    )
    fun observeTotalsByType(start: LocalDate, end: LocalDate): Flow<List<TypeTotal>>

    @Query(
        """
        SELECT t.categoryId AS categoryId,
               c.name AS categoryName,
               c.colorArgb AS colorArgb,
               c.iconKey AS iconKey,
               t.type AS type,
               COALESCE(SUM(t.amount), 0) AS total,
               COUNT(*) AS count
        FROM transactions t
        LEFT JOIN categories c ON c.id = t.categoryId
        WHERE t.date BETWEEN :start AND :end
          AND t.type IN ('INCOME','EXPENSE')
        GROUP BY t.categoryId, t.type
        ORDER BY total DESC
        """
    )
    fun observeCategoryTotals(start: LocalDate, end: LocalDate): Flow<List<CategoryTotal>>

    @Query(
        """
        SELECT accountId AS accountId, type AS type, COALESCE(SUM(amount), 0) AS total
        FROM transactions
        WHERE accountId IS NOT NULL
          AND type IN ('INCOME','EXPENSE')
          AND date BETWEEN :start AND :end
        GROUP BY accountId, type
        """
    )
    fun observeAccountMonthTotals(start: LocalDate, end: LocalDate): Flow<List<AccountMonthTotal>>

    @Query(
        """
        SELECT t.*, 
               c.id AS cat_id, c.name AS cat_name, c.type AS cat_type,
               c.colorArgb AS cat_colorArgb, c.iconKey AS cat_iconKey,
               c.sortOrder AS cat_sortOrder, c.isDefault AS cat_isDefault,
               a.id AS acc_id, a.name AS acc_name, a.type AS acc_type,
               a.initialBalance AS acc_initialBalance, a.colorArgb AS acc_colorArgb,
               a.iconKey AS acc_iconKey, a.sortOrder AS acc_sortOrder,
               a.isArchived AS acc_isArchived,
               a.ledgerScope AS acc_ledgerScope, a.billingDay AS acc_billingDay,
               a.monthlyTarget AS acc_monthlyTarget, a.linkedAccountId AS acc_linkedAccountId,
               b.id AS to_id, b.name AS to_name, b.type AS to_type,
               b.initialBalance AS to_initialBalance, b.colorArgb AS to_colorArgb,
               b.iconKey AS to_iconKey, b.sortOrder AS to_sortOrder,
               b.isArchived AS to_isArchived,
               b.ledgerScope AS to_ledgerScope, b.billingDay AS to_billingDay,
               b.monthlyTarget AS to_monthlyTarget, b.linkedAccountId AS to_linkedAccountId
        FROM transactions t
        LEFT JOIN categories c ON c.id = t.categoryId
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts b ON b.id = t.toAccountId
        WHERE (t.accountId = :accountId OR t.toAccountId = :accountId)
          AND t.date BETWEEN :start AND :end
        ORDER BY t.date DESC, t.time DESC, t.id DESC
        """
    )
    fun observeForAccount(
        accountId: Long,
        start: LocalDate,
        end: LocalDate
    ): Flow<List<TransactionWithCategory>>

    @Query(
        """
        SELECT date AS date, type AS type, COALESCE(SUM(amount), 0) AS total
        FROM transactions
        WHERE date BETWEEN :start AND :end
          AND type IN ('INCOME','EXPENSE')
        GROUP BY date, type
        """
    )
    fun observeDailyTotals(start: LocalDate, end: LocalDate): Flow<List<DailyTotal>>

    @Query("SELECT * FROM transactions WHERE transferGroupId = :groupId")
    suspend fun findByTransferGroupId(groupId: String): List<TransactionEntity>

    @Query(
        """
        SELECT t.*, 
               c.id AS cat_id, c.name AS cat_name, c.type AS cat_type,
               c.colorArgb AS cat_colorArgb, c.iconKey AS cat_iconKey,
               c.sortOrder AS cat_sortOrder, c.isDefault AS cat_isDefault,
               a.id AS acc_id, a.name AS acc_name, a.type AS acc_type,
               a.initialBalance AS acc_initialBalance, a.colorArgb AS acc_colorArgb,
               a.iconKey AS acc_iconKey, a.sortOrder AS acc_sortOrder,
               a.isArchived AS acc_isArchived,
               a.ledgerScope AS acc_ledgerScope, a.billingDay AS acc_billingDay,
               a.monthlyTarget AS acc_monthlyTarget, a.linkedAccountId AS acc_linkedAccountId,
               b.id AS to_id, b.name AS to_name, b.type AS to_type,
               b.initialBalance AS to_initialBalance, b.colorArgb AS to_colorArgb,
               b.iconKey AS to_iconKey, b.sortOrder AS to_sortOrder,
               b.isArchived AS to_isArchived,
               b.ledgerScope AS to_ledgerScope, b.billingDay AS to_billingDay,
               b.monthlyTarget AS to_monthlyTarget, b.linkedAccountId AS to_linkedAccountId
        FROM transactions t
        LEFT JOIN categories c ON c.id = t.categoryId
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts b ON b.id = t.toAccountId
        WHERE t.memo LIKE '%' || :q || '%'
           OR c.name LIKE '%' || :q || '%'
           OR a.name LIKE '%' || :q || '%'
           OR CAST(t.amount AS TEXT) LIKE '%' || :q || '%'
        ORDER BY t.date DESC, t.id DESC
        LIMIT 300
        """
    )
    fun search(q: String): Flow<List<TransactionWithCategory>>

    @Insert
    suspend fun insert(entity: TransactionEntity): Long

    @Insert
    suspend fun insertAll(entities: List<TransactionEntity>): List<Long>

    @Update
    suspend fun update(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM transactions WHERE transferGroupId = :groupId")
    suspend fun deleteByTransferGroupId(groupId: String)

    @Transaction
    suspend fun insertTransfer(out: TransactionEntity, income: TransactionEntity) {
        insert(out)
        insert(income)
    }

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
