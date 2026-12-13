package com.geonwoo.budget.di

import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.data.local.BudgetDatabase
import com.geonwoo.budget.data.local.dao.AccountDao
import com.geonwoo.budget.data.local.dao.BudgetDao
import com.geonwoo.budget.data.local.dao.CategoryDao
import com.geonwoo.budget.data.local.dao.RecurringRuleDao
import com.geonwoo.budget.data.local.dao.TransactionDao
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.BudgetRepository
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.data.repository.RecurringRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.domain.state.MonthSelection
import com.geonwoo.budget.domain.usecase.ApplyRecurringUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.koin.core.context.GlobalContext
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private fun koin() = GlobalContext.get()

    @Provides
    @Singleton
    fun provideDatabase(): BudgetDatabase = koin().get()

    @Provides
    @Singleton
    fun provideAppSettingsStore(): AppSettingsStore = koin().get()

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

    @Provides
    @Singleton
    fun provideAccountRepository(): AccountRepository = koin().get()

    @Provides
    @Singleton
    fun provideCategoryRepository(): CategoryRepository = koin().get()

    @Provides
    @Singleton
    fun provideBudgetRepository(): BudgetRepository = koin().get()

    @Provides
    @Singleton
    fun provideLedgerScopeSelection(): LedgerScopeSelection = koin().get()

    @Provides
    @Singleton
    fun provideMonthSelection(): MonthSelection = koin().get()

    @Provides
    @Singleton
    fun provideTransactionRepository(): TransactionRepository = koin().get()

    @Provides
    @Singleton
    fun provideRecurringRepository(): RecurringRepository = koin().get()

    @Provides
    @Singleton
    fun provideApplyRecurringUseCase(): ApplyRecurringUseCase = koin().get()
}
