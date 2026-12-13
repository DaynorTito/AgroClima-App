package com.example.agroclima.ui.weather

import com.example.agroclima.domain.model.WeatherDay
import com.example.agroclima.domain.model.WeatherDisplayMode

internal object WeatherBlockPresentation {
    fun visibleDays(
        days: List<WeatherDay>,
        mode: WeatherDisplayMode,
        skipToday: Boolean
    ): List<WeatherDay> = when (mode) {
        WeatherDisplayMode.Day -> days.take(1)
        WeatherDisplayMode.Week -> days
            .drop(if (skipToday) 1 else 0)
            .take(if (skipToday) 6 else 7)
    }
}
