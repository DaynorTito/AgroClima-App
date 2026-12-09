package com.example.agroclima.data.work

import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult

internal enum class PreferenceSyncDecision {
    COMPLETE,
    RETRY,
    REJECTED,
    FAILURE
}

internal fun decidePreferenceSync(
    result: AppResult<Unit>,
    attemptCount: Int
): PreferenceSyncDecision =
    when (result) {
        is AppResult.Success -> PreferenceSyncDecision.COMPLETE
        is AppResult.Failure -> when (val error = result.error) {
            AppError.Network -> retryOrFail(attemptCount)
            is AppError.Api -> when {
                error.status == 400 -> PreferenceSyncDecision.REJECTED
                error.status == 401 -> PreferenceSyncDecision.FAILURE
                error.status in 500..599 -> retryOrFail(attemptCount)
                else -> PreferenceSyncDecision.FAILURE
            }
            is AppError.Unexpected -> PreferenceSyncDecision.FAILURE
        }
    }

private fun retryOrFail(attemptCount: Int): PreferenceSyncDecision =
    if (attemptCount < MAX_RETRY_COUNT) {
        PreferenceSyncDecision.RETRY
    } else {
        PreferenceSyncDecision.FAILURE
    }

private const val MAX_RETRY_COUNT = 4
