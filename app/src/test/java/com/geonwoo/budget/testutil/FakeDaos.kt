package com.geonwoo.budget.testutil

import android.content.Context
import com.geonwoo.budget.data.local.dao.AccountBalance
import com.geonwoo.budget.data.local.dao.AccountDao
import com.geonwoo.budget.data.local.dao.AccountMonthTotal
import com.geonwoo.budget.data.local.dao.BudgetDao
import com.geonwoo.budget.data.local.dao.CategoryDao
import com.geonwoo.budget.data.local.dao.CategoryTotal
import com.geonwoo.budget.data.local.dao.DailyTotal
import com.geonwoo.budget.data.local.dao.RecurringRuleDao
import com.geonwoo.budget.data.local.dao.TransactionDao
import com.geonwoo.budget.data.local.dao.TransactionWithCategory
import com.geonwoo.budget.data.local.dao.TypeTotal
import com.geonwoo.budget.data.local.entity.AccountEntity
import com.geonwoo.budget.data.local.entity.BudgetEntity
import com.geonwoo.budget.data.local.entity.CategoryEntity
import com.geonwoo.budget.data.local.entity.RecurringRuleEntity
import com.geonwoo.budget.data.local.entity.TransactionEntity
import com.geonwoo.budget.domain.model.TransactionType
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

fun fakeContext(): Context {
    val ctx = mockk<Context>(relaxed = true)
    every { ctx.applicationContext } returns ctx
    return ctx
}

class FakeCategoryDao(initial: List<CategoryEntity> = emptyList()) : CategoryDao {
    private val items = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeAll(): Flow<List<CategoryEntity>> = items

    override fun observeByType(type: TransactionType): Flow<List<CategoryEntity>> =
        items.map { list -> list.filter { it.type == type }.sortedWith(compareBy({ it.sortOrder }, { it.id })) }

    override suspend fun findById(id: Long): CategoryEntity? = items.value.firstOrNull { it.id == id }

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

class FakeAccountDao(
    initial: List<AccountEntity> = emptyList(),
    private val txItems: MutableStateFlow<List<TransactionEntity>> = MutableStateFlow(emptyList())
) : AccountDao {
    private val items = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    fun current(): List<AccountEntity> = items.value

    override fun observeActive(): Flow<List<AccountEntity>> =
        items.map { list -> list.filter { !it.isArchived }.sortedWith(compareBy({ it.sortOrder }, { it.id })) }

    override fun observeAll(): Flow<List<AccountEntity>> =
        items.map { list -> list.sortedWith(compareBy({ it.isArchived }, { it.sortOrder }, { it.id })) }

    override suspend fun findById(id: Long): AccountEntity? = items.value.firstOrNull { it.id == id }

    override suspend fun count(): Int = items.value.size

    override suspend fun maxSortOrder(): Int? = items.value.maxOfOrNull { it.sortOrder }

    override suspend fun insert(entity: AccountEntity): Long {
        val assigned = if (entity.id == 0L) entity.copy(id = nextId++) else entity
        items.value = items.value + assigned
        return assigned.id
    }

    override suspend fun insertAll(entities: List<AccountEntity>) {
        entities.forEach { insert(it) }
    }

    override suspend fun update(entity: AccountEntity) {
        items.value = items.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun delete(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override fun observeBalances(): Flow<List<AccountBalance>> =
        items.map { accs ->
            val txs = txItems.value
            accs.map { a ->
                val income = txs.filter { it.accountId == a.id && it.type == TransactionType.INCOME }.sumOf { it.amount }
                val expense = txs.filter { it.accountId == a.id && it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                val transferIn = txs.filter { it.toAccountId == a.id && it.type == TransactionType.TRANSFER }.sumOf { it.amount }
                val transferOut = txs.filter { it.accountId == a.id && it.type == TransactionType.TRANSFER }.sumOf { it.amount }
                AccountBalance(a.id, a.initialBalance + income - expense + transferIn - transferOut)
            }
        }

    override suspend fun deleteAll() {
        items.value = emptyList()
    }
}

class FakeBudgetDao(initial: List<BudgetEntity> = emptyList()) : BudgetDao {
    private val items = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeForMonth(ym: String): Flow<List<BudgetEntity>> =
        items.map { list -> list.filter { it.yearMonth == ym || it.yearMonth == "ALL" } }

    override fun observeAll(): Flow<List<BudgetEntity>> = items

    override suspend fun findById(id: Long): BudgetEntity? = items.value.firstOrNull { it.id == id }

    override suspend fun insert(entity: BudgetEntity): Long {
        val assigned = if (entity.id == 0L) entity.copy(id = nextId++) else entity
        items.value = items.value + assigned
        return assigned.id
    }

    override suspend fun update(entity: BudgetEntity) {
        items.value = items.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun delete(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        items.value = emptyList()
    }
}

class FakeRecurringRuleDao(initial: List<RecurringRuleEntity> = emptyList()) : RecurringRuleDao {
    private val items = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeAll(): Flow<List<RecurringRuleEntity>> =
        items.map { list -> list.sortedWith(compareByDescending<RecurringRuleEntity> { it.isActive }.thenBy { it.nextDueDate }) }

    override suspend fun findById(id: Long): RecurringRuleEntity? = items.value.firstOrNull { it.id == id }

    override suspend fun findDue(until: LocalDate): List<RecurringRuleEntity> =
        items.value.filter { it.isActive && it.nextDueDate <= until }

    override suspend fun insert(entity: RecurringRuleEntity): Long {
        val assigned = if (entity.id == 0L) entity.copy(id = nextId++) else entity
        items.value = items.value + assigned
        return assigned.id
    }

    override suspend fun update(entity: RecurringRuleEntity) {
        items.value = items.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun delete(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        items.value = emptyList()
    }
}

class FakeTransactionDao(
    initial: List<TransactionEntity> = emptyList(),
    private val categories: List<CategoryEntity> = emptyList(),
    private val accounts: List<AccountEntity> = emptyList(),
) : TransactionDao {
    val items = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    private fun TransactionEntity.withRelations(): TransactionWithCategory =
        TransactionWithCategory(
            transaction = this,
            category = categories.firstOrNull { it.id == categoryId },
            account = accounts.firstOrNull { it.id == accountId },
            toAccount = accounts.firstOrNull { it.id == toAccountId }
        )

    override fun observeBetween(start: LocalDate, end: LocalDate): Flow<List<TransactionWithCategory>> =
        items.map { list ->
            list.filter { it.date >= start && it.date <= end }
                .sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.time }.thenByDescending { it.id })
                .map { it.withRelations() }
        }

    override suspend fun findById(id: Long): TransactionWithCategory? =
        items.value.firstOrNull { it.id == id }?.withRelations()

    override fun observeTotalsByType(start: LocalDate, end: LocalDate): Flow<List<TypeTotal>> =
        items.map { list ->
            list.filter { it.date >= start && it.date <= end }
                .groupBy { it.type }
                .map { (type, txs) -> TypeTotal(type, txs.sumOf { it.amount }) }
        }

    override fun observeCategoryTotals(start: LocalDate, end: LocalDate): Flow<List<CategoryTotal>> =
        items.map { list ->
            list.filter {
                it.date >= start && it.date <= end &&
                    (it.type == TransactionType.INCOME || it.type == TransactionType.EXPENSE)
            }.groupBy { it.categoryId to it.type }
                .map { (key, txs) ->
                    val cat = categories.firstOrNull { it.id == key.first }
                    CategoryTotal(
                        categoryId = key.first,
                        categoryName = cat?.name,
                        colorArgb = cat?.colorArgb,
                        iconKey = cat?.iconKey,
                        type = key.second,
                        total = txs.sumOf { it.amount },
                        count = txs.size
                    )
                }.sortedByDescending { it.total }
        }

    override fun observeAccountMonthTotals(start: LocalDate, end: LocalDate): Flow<List<AccountMonthTotal>> =
        items.map { list ->
            list.filter {
                it.accountId != null &&
                    (it.type == TransactionType.INCOME || it.type == TransactionType.EXPENSE) &&
                    it.date >= start && it.date <= end
            }.groupBy { it.accountId!! to it.type }
                .map { (key, txs) -> AccountMonthTotal(key.first, key.second, txs.sumOf { it.amount }) }
        }

    override fun observeForAccount(
        accountId: Long,
        start: LocalDate,
        end: LocalDate
    ): Flow<List<TransactionWithCategory>> =
        items.map { list ->
            list.filter {
                (it.accountId == accountId || it.toAccountId == accountId) &&
                    it.date >= start && it.date <= end
            }.sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.time }.thenByDescending { it.id })
                .map { it.withRelations() }
        }

    override fun observeDailyTotals(start: LocalDate, end: LocalDate): Flow<List<DailyTotal>> =
        items.map { list ->
            list.filter {
                it.date >= start && it.date <= end &&
                    (it.type == TransactionType.INCOME || it.type == TransactionType.EXPENSE)
            }.groupBy { it.date to it.type }
                .map { (key, txs) -> DailyTotal(key.first, key.second, txs.sumOf { it.amount }) }
        }

    override suspend fun findByTransferGroupId(groupId: String): List<TransactionEntity> =
        items.value.filter { it.transferGroupId == groupId }

    override fun search(q: String): Flow<List<TransactionWithCategory>> =
        items.map { list ->
            list.map { it.withRelations() }.filter { twc ->
                twc.transaction.memo.contains(q, ignoreCase = true) ||
                    (twc.category?.name?.contains(q, ignoreCase = true) == true) ||
                    (twc.account?.name?.contains(q, ignoreCase = true) == true) ||
                    twc.transaction.amount.toString().contains(q)
            }.sortedWith(compareByDescending<TransactionWithCategory> { it.transaction.date }.thenByDescending { it.transaction.id })
        }

    override suspend fun insert(entity: TransactionEntity): Long {
        val assigned = if (entity.id == 0L) entity.copy(id = nextId++) else entity
        items.value = items.value + assigned
        return assigned.id
    }

    override suspend fun insertAll(entities: List<TransactionEntity>): List<Long> =
        entities.map { insert(it) }

    override suspend fun update(entity: TransactionEntity) {
        items.value = items.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun delete(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun deleteByTransferGroupId(groupId: String) {
        items.value = items.value.filterNot { it.transferGroupId == groupId }
    }

    override suspend fun deleteAll() {
        items.value = emptyList()
    }
}
