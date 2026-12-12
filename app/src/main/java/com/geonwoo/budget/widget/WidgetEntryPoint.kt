package com.geonwoo.budget.widget

import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.BudgetRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun transactionRepository(): TransactionRepository
    fun accountRepository(): AccountRepository
    fun budgetRepository(): BudgetRepository
    fun appSettingsStore(): AppSettingsStore
}
