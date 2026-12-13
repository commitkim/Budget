package com.geonwoo.budget.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import com.geonwoo.budget.data.local.dao.AccountDao
import com.geonwoo.budget.data.local.dao.BudgetDao
import com.geonwoo.budget.data.local.dao.CategoryDao
import com.geonwoo.budget.data.local.dao.RecurringRuleDao
import com.geonwoo.budget.data.local.dao.TransactionDao
import com.geonwoo.budget.data.local.entity.AccountEntity
import com.geonwoo.budget.data.local.entity.BudgetEntity
import com.geonwoo.budget.data.local.entity.CategoryEntity
import com.geonwoo.budget.data.local.entity.RecurringRuleEntity
import com.geonwoo.budget.data.local.entity.TransactionEntity

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        AccountEntity::class,
        BudgetEntity::class,
        RecurringRuleEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
@ConstructedBy(BudgetDatabaseConstructor::class)
abstract class BudgetDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun accountDao(): AccountDao
    abstract fun budgetDao(): BudgetDao
    abstract fun recurringRuleDao(): RecurringRuleDao
}

@Suppress("KotlinNoActualForExpect")
expect object BudgetDatabaseConstructor : RoomDatabaseConstructor<BudgetDatabase> {
    override fun initialize(): BudgetDatabase
}
