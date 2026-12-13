package com.example.agroclima.ui.alerts

import android.content.Context
import androidx.annotation.StringRes
import com.example.agroclima.R
import com.example.agroclima.domain.model.ClimateAlert

object AlertPresentation {
    @StringRes
    fun titleResource(alert: ClimateAlert): Int = when (alert.metric to alert.condition) {
        "tempMin" to "below_minimum" -> R.string.alert_title_temp_low
        "tempMax" to "above_maximum" -> R.string.alert_title_temp_high
        "humidity" to "below_minimum" -> R.string.alert_title_humidity_low
        "humidity" to "above_maximum" -> R.string.alert_title_humidity_high
        "precipitationMm" to "below_minimum" -> R.string.alert_title_rain_low
        "precipitationMm" to "above_maximum" -> R.string.alert_title_rain_high
        else -> R.string.alert_title_unknown
    }

    @StringRes
    fun severityResource(): Int = R.string.severity_warning

    fun description(context: Context, alert: ClimateAlert): String =
        alert.message.takeIf(String::isNotBlank) ?: context.getString(
            R.string.alert_description_fallback,
            alert.plantName,
            java.text.NumberFormat.getNumberInstance().format(alert.observed),
            alert.unit,
            alert.date.toString(),
            java.text.NumberFormat.getNumberInstance().format(alert.limit)
        )
}
