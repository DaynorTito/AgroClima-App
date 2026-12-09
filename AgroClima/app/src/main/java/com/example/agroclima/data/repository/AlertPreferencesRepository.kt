package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import kotlinx.coroutines.flow.Flow

interface AlertPreferencesRepository {
    fun observeAlertsEnabled(): Flow<Boolean>
    suspend fun isDirty(): Boolean
    suspend fun setAlertsEnabled(enabled: Boolean)
    suspend fun refreshFromServerIfClean(): AppResult<Boolean>
    suspend fun syncAlertsEnabled(): AppResult<Unit>
    suspend fun clearDirtyAfterValidationError()
}
