package com.geonwoo.budget.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.geonwoo.budget.data.local.BudgetDatabase
import com.geonwoo.budget.data.local.Seed
import com.geonwoo.budget.data.local.dao.AccountDao
import com.geonwoo.budget.data.local.dao.BudgetDao
import com.geonwoo.budget.data.local.dao.CategoryDao
import com.geonwoo.budget.data.local.dao.RecurringRuleDao
import com.geonwoo.budget.data.local.dao.TransactionDao
import com.geonwoo.budget.data.local.migrations.MIGRATION_1_2
import com.geonwoo.budget.data.local.migrations.MIGRATION_2_3
import com.geonwoo.budget.data.local.migrations.MIGRATION_3_4
import com.geonwoo.budget.data.local.migrations.MIGRATION_4_5
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        categoryDaoProvider: Provider<CategoryDao>,
        accountDaoProvider: Provider<AccountDao>
    ): BudgetDatabase {
        return Room.databaseBuilder(context, BudgetDatabase::class.java, "budgetbook.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                    scope.launch {
                        val cd = categoryDaoProvider.get()
                        if (cd.count() == 0) {
                            cd.insertAll(Seed.defaultCategories())
                        }
                        val ad = accountDaoProvider.get()
                        if (ad.count() == 0) {
                            ad.insertAll(Seed.defaultAccounts())
                        }
                    }
                }
            })
            .build()
    }

    @Provides
    fun provideCategoryDao(db: BudgetDatabase): CategoryDao = db.categoryDao()

    @Provides
    fun provideTransactionDao(db: BudgetDatabase): TransactionDao = db.transactionDao()

    @Provides
    fun provideAccountDao(db: BudgetDatabase): AccountDao = db.accountDao()

    @Provides
    fun provideBudgetDao(db: BudgetDatabase): BudgetDao = db.budgetDao()

    @Provides
    fun provideRecurringRuleDao(db: BudgetDatabase): RecurringRuleDao = db.recurringRuleDao()
}
