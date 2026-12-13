package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.domain.model.ForecastScope
import com.example.agroclima.domain.model.WeatherForecast
import kotlinx.coroutines.flow.Flow

interface ForecastRepository {
    fun observeForecast(scope: ForecastScope): Flow<WeatherForecast?>
    suspend fun refresh(scope: ForecastScope): AppResult<WeatherForecast>
    suspend fun invalidate(scope: ForecastScope)
}
