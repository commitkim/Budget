package com.geonwoo.budget.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.geonwoo.budget.domain.usecase.ApplyRecurringUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class RecurringWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val applyRecurring: ApplyRecurringUseCase
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching { applyRecurring() }
            .fold(
                onSuccess = { Result.success() },
                onFailure = { Result.retry() }
            )
    }

    companion object {
        const val UNIQUE_NAME = "recurring_catchup_periodic"
    }
}
