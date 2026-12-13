package com.geonwoo.budget

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.di.initKoin
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.domain.usecase.ApplyRecurringUseCase
import com.geonwoo.budget.util.WidgetUpdater
import com.geonwoo.budget.widget.SummaryWidget
import com.geonwoo.budget.work.RecurringWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class BudgetApp : Application(), Configuration.Provider {

    @Inject
    lateinit var applyRecurring: ApplyRecurringUseCase

    @Inject
    lateinit var categoryRepo: CategoryRepository

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var settingsStore: AppSettingsStore

    @Inject
    lateinit var ledgerScopeSelection: LedgerScopeSelection

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        initKoin {
            androidContext(this@BudgetApp)
            allowOverride(true)
            modules(
                module {
                    single<WidgetUpdater> { WidgetUpdater { SummaryWidget.requestUpdate(this@BudgetApp) } }
                }
            )
        }
        super.onCreate()
        scope.launch {
            runCatching { categoryRepo.importMissingDefaults() }
            runCatching { applyRecurring() }
        }
        scope.launch {
            settingsStore.flow
                .map { it.livingTabEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    ledgerScopeSelection.setLivingTabEnabled(enabled)
                }
        }
        enqueueRecurringWorker()
    }

    private fun enqueueRecurringWorker() {
        val request = PeriodicWorkRequestBuilder<RecurringWorker>(1L, TimeUnit.DAYS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            RecurringWorker.UNIQUE_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
