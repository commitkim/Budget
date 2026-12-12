package com.geonwoo.budget

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.domain.usecase.ApplyRecurringUseCase
import com.geonwoo.budget.work.RecurringWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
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

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            runCatching { categoryRepo.importMissingDefaults() }
            runCatching { applyRecurring() }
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
