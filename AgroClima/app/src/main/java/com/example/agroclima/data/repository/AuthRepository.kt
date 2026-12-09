package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult

interface AuthRepository {
    suspend fun login(usernameEmail: String, password: String): AppResult<Unit>
    suspend fun logout()
    suspend fun hasToken(): AppResult<Boolean>
}
