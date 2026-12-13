package com.geonwoo.budget.di

import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.geonwoo.budget.data.backup.BackupRepository
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.data.local.BudgetDatabase
import com.geonwoo.budget.data.local.Seed
import com.geonwoo.budget.data.local.migrations.MIGRATION_1_2
import com.geonwoo.budget.data.local.migrations.MIGRATION_2_3
import com.geonwoo.budget.data.local.migrations.MIGRATION_3_4
import com.geonwoo.budget.data.local.migrations.MIGRATION_4_5
import com.geonwoo.budget.data.notification.NotificationCountProvider
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.BudgetRepository
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.data.repository.RecurringRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.domain.state.MonthSelection
import com.geonwoo.budget.domain.usecase.ApplyRecurringUseCase
import com.geonwoo.budget.ui.account.AccountDetailViewModel
import com.geonwoo.budget.ui.account.AccountEditViewModel
import com.geonwoo.budget.ui.account.AccountListViewModel
import com.geonwoo.budget.ui.budget.BudgetEditViewModel
import com.geonwoo.budget.ui.budget.BudgetListViewModel
import com.geonwoo.budget.ui.calendar.CalendarViewModel
import com.geonwoo.budget.ui.category.CategoryEditViewModel
import com.geonwoo.budget.ui.category.CategoryListViewModel
import com.geonwoo.budget.ui.home.HomeViewModel
import com.geonwoo.budget.ui.more.MoreViewModel
import com.geonwoo.budget.ui.recurring.RecurringEditViewModel
import com.geonwoo.budget.ui.recurring.RecurringListViewModel
import com.geonwoo.budget.ui.search.SearchViewModel
import com.geonwoo.budget.ui.settings.BackupViewModel
import com.geonwoo.budget.ui.settings.ThemeViewModel
import com.geonwoo.budget.ui.stats.StatsViewModel
import com.geonwoo.budget.ui.transaction.TransactionEditViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

expect fun platformModule(): Module

fun buildBudgetDatabase(
    builder: RoomDatabase.Builder<BudgetDatabase>,
    onCreatePopulate: (BudgetDatabase) -> Unit,
): BudgetDatabase {
    lateinit var db: BudgetDatabase
    db = builder
        .setDriver(BundledSQLiteDriver())
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
        .addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(connection: SQLiteConnection) {
                super.onCreate(connection)
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    onCreatePopulate(db)
                }
            }
        })
        .build()
    return db
}

val sharedModule: Module = module {
    single<BudgetDatabase> {
        buildBudgetDatabase(get()) { db ->
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                val cd = db.categoryDao()
                if (cd.count() == 0) {
                    cd.insertAll(Seed.defaultCategories())
                }
                val ad = db.accountDao()
                if (ad.count() == 0) {
                    ad.insertAll(Seed.defaultAccounts())
                }
            }
        }
    }

    single { get<BudgetDatabase>().categoryDao() }
    single { get<BudgetDatabase>().transactionDao() }
    single { get<BudgetDatabase>().accountDao() }
    single { get<BudgetDatabase>().budgetDao() }
    single { get<BudgetDatabase>().recurringRuleDao() }

    single { AppSettingsStore(dataStore = get(), widgetUpdater = get()) }

    single { AccountRepository(get()) }
    single { CategoryRepository(get()) }
    single { BudgetRepository(get(), get()) }
    single { TransactionRepository(get(), get()) }
    single { RecurringRepository(get()) }

    single { LedgerScopeSelection() }
    single { MonthSelection() }
    single { ApplyRecurringUseCase(get(), get()) }
    single { BackupRepository(get(), get()) }
    single { NotificationCountProvider.Empty }

    viewModel { SearchViewModel(get()) }
    viewModel { HomeViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { BudgetListViewModel(get(), get(), get(), get(), get()) }
    viewModel { CalendarViewModel(get(), get(), get(), get(), get()) }
    viewModel { StatsViewModel(get(), get(), get(), get()) }
    viewModel { AccountListViewModel(get(), get()) }
    viewModel { AccountEditViewModel(get(), get(), get()) }
    viewModel { AccountDetailViewModel(get(), get(), get()) }
    viewModel { CategoryListViewModel(get()) }
    viewModel { CategoryEditViewModel(get(), get()) }
    viewModel { BudgetEditViewModel(get(), get(), get(), get()) }
    viewModel { RecurringListViewModel(get()) }
    viewModel { RecurringEditViewModel(get(), get(), get(), get()) }
    viewModel { TransactionEditViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { ThemeViewModel(get()) }
    viewModel { BackupViewModel(get()) }
    viewModel { MoreViewModel(get(), get(), get(), get(), get(), get()) }
}

fun initKoin(appDeclaration: KoinApplication.() -> Unit = {}): KoinApplication =
    startKoin {
        appDeclaration()
        modules(platformModule(), sharedModule)
    }
