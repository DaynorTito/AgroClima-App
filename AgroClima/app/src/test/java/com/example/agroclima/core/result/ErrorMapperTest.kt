package com.example.agroclima.core.result

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ErrorMapperTest {
    @Test
    fun mapsDocumentedHttpStatuses() {
        val cases = listOf(
            400 to ApiErrorKind.VALIDATION,
            401 to ApiErrorKind.SESSION_EXPIRED,
            403 to ApiErrorKind.FORBIDDEN,
            404 to ApiErrorKind.NOT_FOUND,
            409 to ApiErrorKind.CONFLICT,
            413 to ApiErrorKind.PAYLOAD_TOO_LARGE,
            422 to ApiErrorKind.BUSINESS_RULE,
            429 to ApiErrorKind.RATE_LIMITED,
            500 to ApiErrorKind.SERVER,
            502 to ApiErrorKind.SERVER,
            503 to ApiErrorKind.SERVER,
            418 to ApiErrorKind.UNKNOWN
        )

        cases.forEach { (status, expected) ->
            assertEquals(expected, ErrorMapper.map(httpException(status)).kind)
        }
    }

    @Test
    fun mapsUnauthorizedCodesWithoutConfusingInvalidCredentialsWithExpiry() {
        assertEquals(
            ApiErrorKind.INVALID_CREDENTIALS,
            ErrorMapper.map(httpException(401, "INVALID_CREDENTIALS")).kind
        )
        assertEquals(
            ApiErrorKind.SESSION_EXPIRED,
            ErrorMapper.map(httpException(401, "SESSION_EXPIRED")).kind
        )
        assertEquals(
            ApiErrorKind.SESSION_EXPIRED,
            ErrorMapper.map(httpException(401, "UNAUTHORIZED")).kind
        )
        assertEquals(
            ApiErrorKind.INVALID_CREDENTIALS,
            ErrorMapper.map(httpException(401), isPublicRequest = true).kind
        )
    }

    @Test
    fun preservesApiCodeMessageAndFieldDetails() {
        val exception = httpException(
            status = 400,
            body = """{"message":"Validation failed","error":{"code":"VALIDATION_ERROR","details":[{"field":"usernameEmail","issue":"Required"}]}}"""
        )

        val error = ErrorMapper.map(exception)

        assertEquals("VALIDATION_ERROR", error.code)
        assertEquals("Validation failed", error.message)
        assertEquals(listOf(FieldIssue("usernameEmail", "Required")), error.details)
    }

    @Test
    fun malformedErrorBodyFallsBackToStatus() {
        val error = ErrorMapper.map(httpException(503, body = "{malformed"))

        assertEquals(ApiErrorKind.SERVER, error.kind)
        assertEquals(null, error.code)
        assertEquals(emptyList<FieldIssue>(), error.details)
    }

    private fun httpException(
        status: Int,
        code: String? = null,
        body: String? = code?.let { """{"error":{"code":"$it"}}""" }
    ): HttpException {
        val responseBody = (body ?: "").toResponseBody("application/json".toMediaType())
        return HttpException(Response.error<Any>(status, responseBody))
    }
}
