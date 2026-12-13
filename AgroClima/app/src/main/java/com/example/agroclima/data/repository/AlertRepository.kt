package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.domain.model.ClimateAlert
import kotlinx.coroutines.flow.Flow

interface AlertRepository {
    fun observeAlerts(cropId: String? = null, unseenOnly: Boolean = false): Flow<List<ClimateAlert>>
    fun observeAlert(alertId: String): Flow<ClimateAlert?>
    suspend fun refresh(): AppResult<Unit>
    suspend fun markSeen(alertId: String)
}
