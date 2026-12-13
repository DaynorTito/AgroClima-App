package com.example.agroclima.ui.species

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import com.example.agroclima.R
import com.example.agroclima.databinding.ViewCareSectionBinding
import com.example.agroclima.domain.model.CachedPlantCare
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

class CareSectionView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {
    private val binding = ViewCareSectionBinding.inflate(
        LayoutInflater.from(context),
        this,
        true
    )

    init {
        orientation = VERTICAL
        binding.careSearchSpecies.setOnClickListener { onSearchSpeciesClick?.invoke() }
        binding.careRetry.setOnClickListener { onRetryClick?.invoke() }
    }

    var onSearchSpeciesClick: (() -> Unit)? = null
    var onRetryClick: (() -> Unit)? = null
    private var canLinkSpecies = true

    fun setCanLinkSpecies(value: Boolean) {
        canLinkSpecies = value
        binding.careSearchSpecies.visibility = if (value) View.VISIBLE else View.GONE
    }

    fun render(state: PlantCareViewModel.PlantCareUiState) {
        binding.careProgress.visibility =
            if (state is PlantCareViewModel.PlantCareUiState.Loading) View.VISIBLE else View.GONE
        binding.careBody.visibility =
            if (state is PlantCareViewModel.PlantCareUiState.Content) View.VISIBLE else View.GONE
        binding.careNoSpeciesGroup.visibility =
            if (state is PlantCareViewModel.PlantCareUiState.NoSpecies) View.VISIBLE else View.GONE
        binding.careSearchSpecies.visibility =
            if (canLinkSpecies && state is PlantCareViewModel.PlantCareUiState.NoSpecies) {
                View.VISIBLE
            } else {
                View.GONE
            }
        binding.careNoData.visibility =
            if (state is PlantCareViewModel.PlantCareUiState.NoCareData) View.VISIBLE else View.GONE
        binding.careError.visibility =
            if (state is PlantCareViewModel.PlantCareUiState.Error) View.VISIBLE else View.GONE
        binding.careRetry.visibility =
            if (state is PlantCareViewModel.PlantCareUiState.Error) View.VISIBLE else View.GONE
        if (state is PlantCareViewModel.PlantCareUiState.Content) {
            bindCare(state.cachedCare, state.showUpdatedAt)
        }
    }

    private fun bindCare(cached: CachedPlantCare, showUpdatedAt: Boolean) {
        val care = cached.care
        with(binding) {
            careWateringRow.visibility =
                if (care.wateringIntervalDays == null) View.GONE else View.VISIBLE
            careWatering.text =
                care.wateringIntervalDays?.let { context.getString(R.string.care_watering, it) }
            careTemperatureRow.visibility =
                if (careRangePresentation(care.temperatureMinC, care.temperatureMaxC) ==
                    CareRangePresentation.Hidden
                ) View.GONE else View.VISIBLE
            careTemperature.text = formatRange(
                care.temperatureMinC,
                care.temperatureMaxC,
                R.string.care_range_celsius,
                "°C"
            )
            careHumidityRow.visibility =
                if (careRangePresentation(
                        care.humidityMinPercent,
                        care.humidityMaxPercent
                    ) == CareRangePresentation.Hidden
                ) View.GONE else View.VISIBLE
            careHumidity.text = formatRange(
                care.humidityMinPercent,
                care.humidityMaxPercent,
                R.string.care_range_percent,
                "%"
            )
            careSunlightRow.visibility =
                if (care.sunlight.isNullOrBlank()) View.GONE else View.VISIBLE
            careSunlight.text = care.sunlight
            careNotes.visibility = if (care.notes.isNullOrBlank()) View.GONE else View.VISIBLE
            careNotes.text = care.notes
            careSource.text = context.getString(R.string.care_source, care.source)
            careUpdated.visibility = if (showUpdatedAt) View.VISIBLE else View.GONE
            if (showUpdatedAt) {
                careUpdated.text = context.getString(
                    R.string.label_updated,
                    android.text.format.DateFormat.getTimeFormat(context)
                        .format(Date(cached.fetchedAtMillis))
                )
            }
        }
    }

    private fun formatRange(
        minimum: Double?,
        maximum: Double?,
        rangeResource: Int,
        unit: String
    ): String {
        val formatter = NumberFormat.getNumberInstance(Locale.getDefault())
        return when (val range = careRangePresentation(minimum, maximum)) {
            is CareRangePresentation.Between -> context.getString(
                rangeResource,
                formatter.format(range.minimum),
                formatter.format(range.maximum)
            )
            is CareRangePresentation.Minimum -> context.getString(
                R.string.care_min,
                context.getString(
                    R.string.care_value_with_unit,
                    formatter.format(range.value),
                    unit
                )
            )
            is CareRangePresentation.Maximum -> context.getString(
                R.string.care_max,
                context.getString(
                    R.string.care_value_with_unit,
                    formatter.format(range.value),
                    unit
                )
            )
            CareRangePresentation.Hidden -> ""
        }
    }
}

internal sealed interface CareRangePresentation {
    data class Between(val minimum: Double, val maximum: Double) : CareRangePresentation
    data class Minimum(val value: Double) : CareRangePresentation
    data class Maximum(val value: Double) : CareRangePresentation
    data object Hidden : CareRangePresentation
}

internal fun careRangePresentation(
    minimum: Double?,
    maximum: Double?
): CareRangePresentation =
    when {
        minimum != null && maximum != null ->
            CareRangePresentation.Between(minimum, maximum)
        minimum != null -> CareRangePresentation.Minimum(minimum)
        maximum != null -> CareRangePresentation.Maximum(maximum)
        else -> CareRangePresentation.Hidden
    }
