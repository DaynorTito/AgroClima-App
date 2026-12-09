package com.example.agroclima.data.work

import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import org.junit.Assert.assertEquals
import org.junit.Test

class PreferenceSyncDecisionTest {
    @Test
    fun serverValidationRejectionAndUnauthorizedFailWithoutRetry() {
        assertEquals(
            PreferenceSyncDecision.REJECTED,
            decidePreferenceSync(AppResult.Failure(apiError(400)), 0)
        )
        assertEquals(
            PreferenceSyncDecision.FAILURE,
            decidePreferenceSync(AppResult.Failure(apiError(401)), 0)
        )
    }

    @Test
    fun networkAndServerErrorsRetryAtMostFiveTotalAttempts() {
        assertEquals(
            PreferenceSyncDecision.RETRY,
            decidePreferenceSync(AppResult.Failure(AppError.Network), 0)
        )
        assertEquals(
            PreferenceSyncDecision.RETRY,
            decidePreferenceSync(AppResult.Failure(apiError(503)), 3)
        )
        assertEquals(
            PreferenceSyncDecision.FAILURE,
            decidePreferenceSync(AppResult.Failure(apiError(503)), 4)
        )
    }

    @Test
    fun successfulRequestCompletesWithoutRetry() {
        assertEquals(
            PreferenceSyncDecision.COMPLETE,
            decidePreferenceSync(AppResult.Success(Unit), 4)
        )
    }

    private fun apiError(status: Int) = AppError.Api(
        kind = ApiErrorKind.UNKNOWN,
        status = status,
        code = null,
        message = null,
        details = emptyList()
    )
}
