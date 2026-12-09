package com.example.agroclima.data.repository

import android.util.Log
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.remote.api.AuthApi
import com.example.agroclima.data.remote.dto.LoginRequestDto
import com.example.agroclima.data.session.SessionHooks
import com.example.agroclima.data.session.SessionManager
import kotlinx.coroutines.CancellationException

class AuthRepositoryImpl(
    private val authApi: AuthApi,
    private val sessionManager: SessionManager,
    private val sessionHooks: SessionHooks
) : AuthRepository {
    override suspend fun login(
        usernameEmail: String,
        password: String
    ): AppResult<Unit> {
        return safeApiCall(isPublicRequest = true) {
            val response = authApi.login(LoginRequestDto(usernameEmail, password))
            if (response.token.isBlank()) {
                throw IllegalStateException("Login response did not contain a token.")
            }
            sessionManager.saveToken(response.token)
            sessionHooks.runPostLoginHooks()
            Unit
        }
    }

    override suspend fun logout() {
        sessionHooks.runLogoutHooks()
        try {
            sessionManager.clear()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            Log.e(TAG, "The session token could not be cleared.")
        }
        sessionHooks.runLocalDataCleaners()
    }

    override suspend fun hasToken(): AppResult<Boolean> =
        safeApiCall { !sessionManager.readToken().isNullOrEmpty() }

    private companion object {
        const val TAG = "AgroClimaSession"
    }
}
