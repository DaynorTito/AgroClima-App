package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.local.db.dao.ForecastCacheDao
import com.example.agroclima.data.local.db.entity.ForecastCacheEntity
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.remote.api.ForecastApi
import com.example.agroclima.data.remote.dto.ForecastDto
import com.example.agroclima.data.remote.dto.ForecastDayDto
import com.example.agroclima.domain.model.ForecastScope
import com.example.agroclima.domain.model.WeatherDay
import com.example.agroclima.domain.model.WeatherForecast
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.time.Instant
import java.time.LocalDate

class ForecastRepositoryImpl(
    private val api: ForecastApi,
    private val cacheDao: ForecastCacheDao
) : ForecastRepository {
    override fun observeForecast(scope: ForecastScope): Flow<WeatherForecast?> =
        cacheDao.observe(scope.key).map { entity -> entity?.toDomain() }

    override suspend fun refresh(scope: ForecastScope): AppResult<WeatherForecast> =
        safeApiCall {
            val dto = when (scope) {
                ForecastScope.User -> api.getUserForecast(WEEK_RANGE).forecast
                is ForecastScope.Crop -> api.getCropForecast(scope.id, WEEK_RANGE).forecast
            }
            val fetchedAt = Instant.parse(dto.fetchedAt)
            cacheDao.upsert(
                ForecastCacheEntity(
                    scopeKey = scope.key,
                    range = WEEK_RANGE,
                    json = JsonProvider.json.encodeToString(dto),
                    fetchedAt = fetchedAt.toEpochMilli()
                )
            )
            dto.toDomain()
        }

    override suspend fun invalidate(scope: ForecastScope) {
        cacheDao.delete(scope.key)
    }

    private fun ForecastCacheEntity.toDomain(): WeatherForecast =
        JsonProvider.json.decodeFromString<ForecastDto>(json).toDomain()

    private fun ForecastDto.toDomain() = WeatherForecast(
        latitude = location.latitude,
        longitude = location.longitude,
        source = source,
        fetchedAt = Instant.parse(fetchedAt),
        days = daily.map { it.toDomain() }
    )

    private fun ForecastDayDto.toDomain() = WeatherDay(
        date = LocalDate.parse(date),
        tempMin = tempMin,
        tempMax = tempMax,
        precipitationMm = precipitationMm,
        precipitationProbability = precipitationProbability,
        humidity = humidity,
        weatherCode = weatherCode
    )

    private companion object {
        const val WEEK_RANGE = "week"
    }
}
