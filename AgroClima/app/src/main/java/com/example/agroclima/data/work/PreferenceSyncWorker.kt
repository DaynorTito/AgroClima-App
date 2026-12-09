package com.example.agroclima.data.work

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.agroclima.AgroClimaApp
import com.example.agroclima.core.result.AppResult

class PreferenceSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as AgroClimaApp).appContainer
        if (!container.alertPreferencesRepository.isDirty()) return Result.success()

        val result = container.alertPreferencesRepository.syncAlertsEnabled()
        return when (decidePreferenceSync(result, runAttemptCount)) {
            PreferenceSyncDecision.COMPLETE -> {
                if (container.alertPreferencesRepository.isDirty()) {
                    container.preferenceSyncScheduler.enqueueAfterCurrent()
                }
                Result.success()
            }
            PreferenceSyncDecision.RETRY -> Result.retry()
            PreferenceSyncDecision.REJECTED -> {
                container.alertPreferencesRepository.clearDirtyAfterValidationError()
                Log.e(TAG, "Alert preferences were rejected by the server.")
                Result.failure()
            }
            PreferenceSyncDecision.FAILURE -> {
                if (
                    result is AppResult.Failure &&
                    result.error is com.example.agroclima.core.result.AppError.Unexpected
                ) {
                    Log.e(TAG, "Alert preferences could not be synchronized.")
                }
                Result.failure()
            }
        }
    }

    private companion object {
        const val TAG = "PreferenceSyncWorker"
    }
}
