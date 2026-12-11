package com.example.agroclima.ui.species

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.example.agroclima.R
import com.example.agroclima.databinding.ViewCareSectionBinding
import com.example.agroclima.domain.model.PlantCare

class CareSection @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {
    private val binding = ViewCareSectionBinding.inflate(
        LayoutInflater.from(context),
        this,
        true
    )

    fun renderLoading() {
        binding.careLoading.isVisible = true
        binding.careContent.isVisible = false
        binding.careError.isVisible = false
    }

    fun renderCare(care: PlantCare) {
        binding.careLoading.isVisible = false
        binding.careError.isVisible = false
        binding.careContent.isVisible = true

        binding.careWatering.isVisible = care.wateringIntervalDays != null
        care.wateringIntervalDays?.let {
            binding.careWatering.text =
                context.getString(R.string.care_watering, it)
        }

        val temperature = formatRange(
            care.temperatureMinC,
            care.temperatureMaxC,
            R.string.care_range_celsius,
            R.string.care_min,
            R.string.care_max,
            "°C"
        )
        binding.careTemperature.isVisible = temperature != null
        binding.careTemperature.text = temperature

        val humidity = formatRange(
            care.humidityMinPercent?.toDouble(),
            care.humidityMaxPercent?.toDouble(),
            R.string.care_range_percent,
            R.string.care_min,
            R.string.care_max,
            "%"
        )
        binding.careHumidity.isVisible = humidity != null
        binding.careHumidity.text = humidity

        binding.careSunlight.isVisible = !care.sunlight.isNullOrBlank()
        binding.careSunlight.text = care.sunlight
        binding.careNotes.isVisible = !care.notes.isNullOrBlank()
        binding.careNotes.text = care.notes
        binding.careSource.text =
            context.getString(R.string.care_source, care.source)
    }

    fun renderNoSpecies(onSearch: () -> Unit) {
        renderError(R.string.care_no_species, true, onSearch)
    }

    fun renderNoData() {
        renderError(R.string.care_no_data, false, null)
    }

    fun renderError(messageResource: Int, showSearch: Boolean, onSearch: (() -> Unit)? = null) {
        binding.careLoading.isVisible = false
        binding.careContent.isVisible = false
        binding.careError.isVisible = true
        binding.careErrorText.setText(messageResource)
        binding.careSearchSpecies.isVisible = showSearch
        binding.careSearchSpecies.setOnClickListener {
            onSearch?.invoke()
        }
    }

    private fun formatRange(
        min: Double?,
        max: Double?,
        rangeResource: Int,
        minResource: Int,
        maxResource: Int,
        suffix: String
    ): String? {
        fun format(value: Double): String =
            if (value == value.toLong().toDouble()) {
                value.toLong().toString()
            } else {
                String.format(java.util.Locale.getDefault(), "%.1f", value)
            }

        return when {
            min != null && max != null ->
                context.getString(rangeResource, format(min), format(max))
            min != null ->
                context.getString(minResource, "${format(min)} $suffix")
            max != null ->
                context.getString(maxResource, "${format(max)} $suffix")
            else -> null
        }
    }
}
