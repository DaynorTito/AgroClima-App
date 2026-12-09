package com.example.agroclima.core.result

sealed interface AppError {
    data object Network : AppError

    data class Api(
        val kind: ApiErrorKind,
        val status: Int,
        val code: String?,
        val message: String?,
        val details: List<FieldIssue>
    ) : AppError

    data class Unexpected(val cause: Throwable?) : AppError
}

data class FieldIssue(
    val field: String,
    val issue: String
)
