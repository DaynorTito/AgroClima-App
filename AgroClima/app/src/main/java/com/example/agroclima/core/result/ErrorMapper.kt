package com.example.agroclima.core.result

import com.example.agroclima.data.remote.dto.ErrorEnvelopeDto
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import retrofit2.HttpException
import java.io.IOException

object ErrorMapper {
    private val errorJson = Json {
        ignoreUnknownKeys = true
    }

    fun map(exception: HttpException, isPublicRequest: Boolean = false): AppError.Api {
        val response = exception.response()
        val envelope = response?.errorBody()?.let(::decodeErrorBody)
        val code = envelope?.error?.code

        return AppError.Api(
            kind = kindFor(exception.code(), code, isPublicRequest),
            status = exception.code(),
            code = code,
            message = envelope?.message,
            details = envelope?.error?.details.orEmpty().map { issue ->
                FieldIssue(field = issue.field, issue = issue.issue)
            }
        )
    }

    private fun decodeErrorBody(body: ResponseBody): ErrorEnvelopeDto? {
        val source = try {
            body.string()
        } catch (_: IOException) {
            return null
        }

        return try {
            errorJson.decodeFromString<ErrorEnvelopeDto>(source)
        } catch (_: SerializationException) {
            null
        }
    }

    private fun kindFor(status: Int, code: String?, isPublicRequest: Boolean): ApiErrorKind =
        when (status) {
            400 -> ApiErrorKind.VALIDATION
            401 -> when {
                code == "INVALID_CREDENTIALS" -> ApiErrorKind.INVALID_CREDENTIALS
                isPublicRequest && code == null -> ApiErrorKind.INVALID_CREDENTIALS
                else -> ApiErrorKind.SESSION_EXPIRED
            }
            403 -> ApiErrorKind.FORBIDDEN
            404 -> ApiErrorKind.NOT_FOUND
            409 -> ApiErrorKind.CONFLICT
            413 -> ApiErrorKind.PAYLOAD_TOO_LARGE
            422 -> ApiErrorKind.BUSINESS_RULE
            429 -> ApiErrorKind.RATE_LIMITED
            in 500..599 -> ApiErrorKind.SERVER
            else -> ApiErrorKind.UNKNOWN
        }
}
