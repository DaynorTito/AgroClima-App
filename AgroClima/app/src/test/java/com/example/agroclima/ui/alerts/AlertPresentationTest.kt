package com.example.agroclima.ui.alerts

import com.example.agroclima.R
import com.example.agroclima.domain.model.ClimateAlert
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class AlertPresentationTest {
    @Test
    fun derivesEverySupportedAlertTitleAndFallsBackForUnknownPairs() {
        val cases = listOf(
            Triple("tempMin", "below_minimum", R.string.alert_title_temp_low),
            Triple("tempMax", "above_maximum", R.string.alert_title_temp_high),
            Triple("humidity", "below_minimum", R.string.alert_title_humidity_low),
            Triple("humidity", "above_maximum", R.string.alert_title_humidity_high),
            Triple("precipitationMm", "below_minimum", R.string.alert_title_rain_low),
            Triple("precipitationMm", "above_maximum", R.string.alert_title_rain_high),
            Triple("unknown", "unknown", R.string.alert_title_unknown)
        )
        cases.forEach { (metric, condition, expected) ->
            assertEquals(expected, AlertPresentation.titleResource(alert(metric, condition)))
        }
    }

    private fun alert(metric: String, condition: String) = ClimateAlert(
        id = "alert-id",
        cropId = "crop-id",
        cropName = "Crop",
        plantId = "plant-id",
        plantName = "Plant",
        date = LocalDate.parse("2026-12-01"),
        metric = metric,
        condition = condition,
        observed = 1.0,
        limit = 2.0,
        unit = "C",
        severity = com.example.agroclima.domain.model.AlertSeverity.Warning,
        message = "",
        seen = false,
        generatedAt = Instant.parse("2026-12-01T00:00:00Z"),
        fetchedAtMillis = 0
    )
}
