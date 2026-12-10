package com.example.agroclima.ui.common

import androidx.annotation.StringRes
import com.example.agroclima.R
import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.core.result.AppError

sealed interface ErrorPresentation {
    data class FieldErrors(val issues: Map<String, String>) : ErrorPresentation
    data class Dialog(@StringRes val messageResource: Int = R.string.error_generic) :
        ErrorPresentation
    data object ForbiddenAndBack : ErrorPresentation
    data object NotFoundAndBack : ErrorPresentation
    data object SessionExpiredHandledByShell : ErrorPresentation
    data class Snackbar(@StringRes val messageResource: Int) : ErrorPresentation
    data class CachedDataSnackbar(@StringRes val messageResource: Int) : ErrorPresentation
}

fun mapErrorPresentation(
    error: AppError,
    hasCachedData: Boolean = false
): ErrorPresentation =
    when (error) {
        AppError.Network ->
            if (hasCachedData) {
                ErrorPresentation.CachedDataSnackbar(R.string.msg_refresh_failed_cached)
            } else {
                ErrorPresentation.Dialog()
            }
        is AppError.Unexpected ->
            if (hasCachedData) {
                ErrorPresentation.CachedDataSnackbar(R.string.msg_refresh_failed_cached)
            } else {
                ErrorPresentation.Dialog()
            }
        is AppError.Api -> when (error.kind) {
            ApiErrorKind.VALIDATION -> {
                val issues = error.details.associate { it.field to it.issue }
                if (issues.isEmpty()) ErrorPresentation.Dialog()
                else ErrorPresentation.FieldErrors(issues)
            }
            ApiErrorKind.INVALID_CREDENTIALS ->
                ErrorPresentation.Dialog(R.string.login_error_credentials)
            ApiErrorKind.SESSION_EXPIRED ->
                ErrorPresentation.SessionExpiredHandledByShell
            ApiErrorKind.FORBIDDEN ->
                ErrorPresentation.ForbiddenAndBack
            ApiErrorKind.NOT_FOUND ->
                ErrorPresentation.NotFoundAndBack
            ApiErrorKind.CONFLICT ->
                if (error.details.isEmpty()) {
                    ErrorPresentation.Dialog()
                } else {
                    ErrorPresentation.FieldErrors(
                        error.details.associate { it.field to it.issue }
                    )
                }
            ApiErrorKind.PAYLOAD_TOO_LARGE ->
                ErrorPresentation.Snackbar(R.string.photo_error_too_large)
            ApiErrorKind.BUSINESS_RULE ->
                ErrorPresentation.Dialog()
            ApiErrorKind.RATE_LIMITED ->
                ErrorPresentation.Snackbar(R.string.msg_too_many_requests)
            ApiErrorKind.SERVER, ApiErrorKind.UNKNOWN ->
                if (hasCachedData) {
                    ErrorPresentation.CachedDataSnackbar(R.string.msg_refresh_failed_cached)
                } else {
                    ErrorPresentation.Dialog()
                }
        }
    }
