package com.example.agroclima.ui.weather

import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import com.example.agroclima.R
import com.example.agroclima.databinding.ItemWeatherDayBinding
import com.example.agroclima.databinding.ViewWeatherBlockBinding
import com.example.agroclima.domain.model.WeatherBlockState
import com.example.agroclima.domain.model.WeatherDay
import com.example.agroclima.domain.model.WeatherDisplayMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

class WeatherBlockView @JvmOverloads constructor(
    context: android.content.Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {
    private val binding = ViewWeatherBlockBinding.inflate(LayoutInflater.from(context), this, true)
    var onModeChanged: ((WeatherDisplayMode) -> Unit)? = null

    init {
        orientation = VERTICAL
        binding.weatherModeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                onModeChanged?.invoke(
                    if (checkedId == R.id.weather_mode_day) WeatherDisplayMode.Day
                    else WeatherDisplayMode.Week
                )
            }
        }
        binding.weatherAttribution.setOnClickListener {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(OPEN_METEO_URL))
            )
        }
    }

    fun render(state: WeatherBlockState) {
        val forecast = state.forecast
        binding.weatherModeGroup.check(
            if (state.mode == WeatherDisplayMode.Day) R.id.weather_mode_day
            else R.id.weather_mode_week
        )
        binding.weatherRows.removeAllViews()
        if (forecast == null) {
            binding.weatherAttribution.visibility = View.GONE
            binding.weatherUpdated.visibility = View.GONE
            return
        }

        val visibleDays = WeatherBlockPresentation.visibleDays(
            forecast.days,
            state.mode,
            state.skipToday
        )
        visibleDays.forEach { day ->
            val row = ItemWeatherDayBinding.inflate(
                LayoutInflater.from(context),
                binding.weatherRows,
                false
            )
            bindDay(row, day)
            binding.weatherRows.addView(row.root)
        }
        binding.weatherAttribution.visibility = View.VISIBLE
        binding.weatherUpdated.visibility = View.VISIBLE
        binding.weatherUpdated.text = context.getString(
            R.string.weather_updated,
            DateFormat.getTimeFormat(context).format(Date.from(forecast.fetchedAt))
        )
    }

    private fun bindDay(binding: ItemWeatherDayBinding, day: WeatherDay) {
        val today = LocalDate.now()
        val dateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
        binding.weatherDate.text = if (day.date == today) {
            context.getString(R.string.weather_today, day.date.format(dateFormatter))
        } else {
            day.date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
        }
        binding.weatherTemperature.text = context.getString(
            R.string.weather_temp_range,
            format(day.tempMin),
            format(day.tempMax)
        )
        binding.weatherPrecipitation.text = context.getString(
            R.string.weather_precip,
            format(day.precipitationMm),
            format(day.precipitationProbability)
        )
        binding.weatherHumidity.text = context.getString(
            R.string.weather_humidity,
            format(day.humidity)
        )
        binding.weatherCodeIcon.visibility = View.GONE
        val weatherCode = day.weatherCode?.let(::weatherIcon)
        if (weatherCode != null) {
            val (icon, label) = weatherCode
            binding.weatherCodeIcon.setImageResource(icon)
            binding.weatherCodeIcon.contentDescription = context.getString(label)
            binding.weatherCodeIcon.visibility = View.VISIBLE
        }
        val textGroup = binding.weatherDate.parent as View
        val layoutParams = textGroup.layoutParams as LinearLayout.LayoutParams
        layoutParams.marginStart = if (weatherCode == null) 0 else {
            resources.getDimensionPixelSize(R.dimen.list_item_spacing)
        }
        textGroup.layoutParams = layoutParams
    }

    private fun format(value: Double?): String {
        if (value == null) return context.getString(R.string.weather_empty_value)
        return NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            maximumFractionDigits = 1
            minimumFractionDigits = 0
        }.format(value)
    }

    private fun weatherIcon(code: Int): Pair<Int, Int>? = when (code) {
        0 -> R.drawable.ic_weather_clear to R.string.weather_clear
        1, 2, 3 -> R.drawable.ic_weather_cloud to R.string.weather_partly_cloudy
        45, 48 -> R.drawable.ic_weather_fog to R.string.weather_fog
        in 51..57 -> R.drawable.ic_weather_drizzle to R.string.weather_drizzle
        in 61..67, in 80..82 -> R.drawable.ic_weather_rain to R.string.weather_rain
        in 71..77, 85, 86 -> R.drawable.ic_weather_snow to R.string.weather_snow
        in 95..99 -> R.drawable.ic_weather_thunderstorm to R.string.weather_thunderstorm
        else -> null
    }

    private companion object {
        const val OPEN_METEO_URL = "https://open-meteo.com"
    }
}
