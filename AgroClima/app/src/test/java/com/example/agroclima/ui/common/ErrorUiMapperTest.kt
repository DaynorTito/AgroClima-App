package com.example.agroclima.ui.common

import com.example.agroclima.R
import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.FieldIssue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorUiMapperTest {
    @Test
    fun validationMapsFieldIssues() {
        val presentation = mapErrorPresentation(
            AppError.Api(
                kind = ApiErrorKind.VALIDATION,
                status = 400,
                code = "VALIDATION_ERROR",
                message = null,
                details = listOf(FieldIssue("name", "Name is required"))
            )
        )

        assertEquals(
            mapOf("name" to "Name is required"),
            (presentation as ErrorPresentation.FieldErrors).issues
        )
    }

    @Test
    fun forbiddenAndNotFoundNavigateBack() {
        val forbidden = AppError.Api(
            ApiErrorKind.FORBIDDEN,
            403,
            "FORBIDDEN",
            null,
            emptyList()
        )
        val notFound = AppError.Api(
            ApiErrorKind.NOT_FOUND,
            404,
            "NOT_FOUND",
            null,
            emptyList()
        )

        assertTrue(
            mapErrorPresentation(forbidden) is ErrorPresentation.ForbiddenAndBack
        )
        assertTrue(
            mapErrorPresentation(notFound) is ErrorPresentation.NotFoundAndBack
        )
    }

    @Test
    fun networkUsesCachedSnackbarWhenCacheExists() {
        val presentation = mapErrorPresentation(AppError.Network, hasCachedData = true)

        assertEquals(
            R.string.msg_refresh_failed_cached,
            (presentation as ErrorPresentation.CachedDataSnackbar).messageResource
        )
    }

    @Test
    fun sessionAndRateLimitUseSpecifiedPresentations() {
        val session = AppError.Api(
            ApiErrorKind.SESSION_EXPIRED,
            401,
            "SESSION_EXPIRED",
            null,
            emptyList()
        )
        val rateLimited = AppError.Api(
            ApiErrorKind.RATE_LIMITED,
            429,
            "RATE_LIMITED",
            null,
            emptyList()
        )

        assertTrue(
            mapErrorPresentation(session) is ErrorPresentation.SessionExpiredHandledByShell
        )
        assertEquals(
            R.string.msg_too_many_requests,
            (mapErrorPresentation(rateLimited) as ErrorPresentation.Snackbar).messageResource
        )
    }
}
