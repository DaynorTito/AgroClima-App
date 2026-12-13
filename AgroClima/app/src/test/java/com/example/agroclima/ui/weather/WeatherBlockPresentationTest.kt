package com.example.agroclima.ui.weather

import com.example.agroclima.domain.model.WeatherDay
import com.example.agroclima.domain.model.WeatherDisplayMode
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherBlockPresentationTest {
    private val days = (0..7).map { offset ->
        WeatherDay(
            date = LocalDate.of(2026, 12, 1).plusDays(offset.toLong()),
            tempMin = null,
            tempMax = null,
            precipitationMm = null,
            precipitationProbability = null,
            humidity = null,
            weatherCode = null
        )
    }

    @Test
    fun dayModeShowsTodayAndWeekModeShowsSevenDays() {
        assertEquals(
            listOf(days.first()),
            WeatherBlockPresentation.visibleDays(days, WeatherDisplayMode.Day, skipToday = false)
        )
        assertEquals(
            days.take(7),
            WeatherBlockPresentation.visibleDays(days, WeatherDisplayMode.Week, skipToday = false)
        )
    }

    @Test
    fun homeWeekModeOmitsTodayAndShowsAtMostSixFurtherDays() {
        assertEquals(
            days.drop(1).take(6),
            WeatherBlockPresentation.visibleDays(days, WeatherDisplayMode.Week, skipToday = true)
        )
    }
}
