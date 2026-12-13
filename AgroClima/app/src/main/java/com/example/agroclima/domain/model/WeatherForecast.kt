package com.example.agroclima.domain.model

import java.time.Instant
import java.time.LocalDate

sealed interface ForecastScope {
    data object User : ForecastScope
    data class Crop(val id: String) : ForecastScope

    val key: String
        get() = when (this) {
            User -> USER_SCOPE_KEY
            is Crop -> id
        }

    private companion object {
        const val USER_SCOPE_KEY = "user"
    }
}

data class WeatherForecast(
    val latitude: Double,
    val longitude: Double,
    val source: String,
    val fetchedAt: Instant,
    val days: List<WeatherDay>
)

data class WeatherDay(
    val date: LocalDate,
    val tempMin: Double?,
    val tempMax: Double?,
    val precipitationMm: Double?,
    val precipitationProbability: Double?,
    val humidity: Double?,
    val weatherCode: Int?
)

enum class WeatherDisplayMode {
    Day,
    Week
}

data class WeatherBlockState(
    val forecast: WeatherForecast?,
    val mode: WeatherDisplayMode = WeatherDisplayMode.Week,
    val skipToday: Boolean = false
)
