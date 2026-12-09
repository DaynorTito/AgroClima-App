package com.example.agroclima.data.remote

import com.example.agroclima.data.remote.dto.ErrorEnvelopeDto
import com.example.agroclima.data.session.SessionManager
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val isPublicRequest = originalRequest.header(PUBLIC_HEADER)
            ?.equals(PUBLIC_VALUE, ignoreCase = true) == true
        val requestBuilder = originalRequest.newBuilder()
            .removeHeader(PUBLIC_HEADER)
            .removeHeader(AUTHORIZATION_HEADER)

        if (!isPublicRequest) {
            val token = runBlocking { sessionManager.readToken() }
            if (!token.isNullOrEmpty()) {
                requestBuilder.header(AUTHORIZATION_HEADER, "Bearer $token")
            }
        }

        val response = chain.proceed(requestBuilder.build())
        if (
            response.code == UNAUTHORIZED_STATUS &&
            !isPublicRequest &&
            shouldInvalidateSession(response)
        ) {
            runBlocking { sessionManager.invalidate() }
        }
        return response
    }

    private fun shouldInvalidateSession(response: Response): Boolean {
        val code = errorCode(response)
        return code == null || code == SESSION_EXPIRED_CODE || code == UNAUTHORIZED_CODE
    }

    private fun errorCode(response: Response): String? =
        try {
            JsonProvider.json.decodeFromString<ErrorEnvelopeDto>(
                response.peekBody(MAX_ERROR_BODY_BYTES).string()
            ).error?.code
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            null
        }

    private companion object {
        const val PUBLIC_HEADER = "X-Public"
        const val PUBLIC_VALUE = "true"
        const val AUTHORIZATION_HEADER = "Authorization"
        const val UNAUTHORIZED_STATUS = 401
        const val SESSION_EXPIRED_CODE = "SESSION_EXPIRED"
        const val UNAUTHORIZED_CODE = "UNAUTHORIZED"
        const val MAX_ERROR_BODY_BYTES = 100 * 1024L
    }
}
