package com.example.agroclima.ui.home

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentHomeBinding
import com.example.agroclima.domain.model.WeatherBlockState
import com.example.agroclima.domain.model.WeatherDay
import com.example.agroclima.ui.alerts.AlertListAdapter
import com.example.agroclima.ui.alerts.AlertPresentation
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class HomeFragment : Fragment(R.layout.fragment_home) {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: HomeViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            HomeViewModel(
                savedState,
                container.userRepository,
                container.forecastRepository,
                container.alertRepository,
                container.cropRepository
            )
        }
    }
    private val alertsAdapter by lazy { AlertListAdapter(viewModel::openAlert) }
    private val cropsAdapter = HomeCropAdapter(::openCrop)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHomeBinding.bind(view)
        binding.homeAlertsList.layoutManager = LinearLayoutManager(requireContext())
        binding.homeAlertsList.adapter = alertsAdapter
        binding.homeCropsList.layoutManager = LinearLayoutManager(requireContext())
        binding.homeCropsList.adapter = cropsAdapter
        binding.homeAlertsList.isNestedScrollingEnabled = false
        binding.homeCropsList.isNestedScrollingEnabled = false
        binding.homeRefresh.setOnRefreshListener { viewModel.refresh() }
        binding.homeWeatherBlock.onModeChanged = viewModel::selectWeatherMode
        binding.homeAlertsSeeAll.setOnClickListener {
            findNavController().navigate(R.id.alertsFragment)
        }
        binding.homeCropsSeeAll.setOnClickListener {
            findNavController().navigate(R.id.cropsFragment)
        }
        binding.homeCreateCrop.setOnClickListener {
            findNavController().navigate(R.id.action_global_crop_form)
        }
        observeState()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshIfStale()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun openCrop(crop: com.example.agroclima.domain.model.CropSummary) {
        findNavController().navigate(
            HomeFragmentDirections.actionGlobalCropDetails(
                crop.id,
                "PLANTS",
                false
            )
        )
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            HomeViewModel.HomeEvent.RefreshFailedWithCache ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.msg_refresh_failed_cached,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            is HomeViewModel.HomeEvent.OpenAlert ->
                                findNavController().navigate(
                                    HomeFragmentDirections.actionGlobalAlertDetails(event.alertId)
                                )
                        }
                    }
                }
            }
        }
    }

    private fun render(state: HomeViewModel.HomeUiState) = with(binding) {
        homeRefresh.isRefreshing = state.isRefreshing
        homeLocation.isVisible = state.profile != null
        homeLocationProgress.isVisible = state.profileLoading && state.profile == null
        state.profile?.let { homeLocation.text = HomePresentation.locationText(requireContext(), it) }

        val forecast = state.forecast
        homeTodayCard.isVisible = forecast != null
        homeForecastError.isVisible = forecast == null && state.forecastError
        homeWeatherProgress.isVisible = forecast == null && state.forecastLoading
        homeWeatherBlock.isVisible = forecast != null
        homeWeatherBlock.render(
            WeatherBlockState(
                forecast = forecast,
                mode = state.mode,
                skipToday = state.mode == com.example.agroclima.domain.model.WeatherDisplayMode.Week
            )
        )
        renderToday(forecast?.days?.firstOrNull())

        alertsAdapter.submitList(state.alerts.take(MAX_SECTION_ITEMS))
        homeAlertsList.isVisible = state.alerts.isNotEmpty()
        homeAlertsProgress.isVisible =
            state.alertsLoading && state.alerts.isEmpty() && !state.alertsCachePresent
        homeAlertsEmpty.isVisible =
            state.alerts.isEmpty() && !state.alertsError && !homeAlertsProgress.isVisible
        homeAlertsError.isVisible = state.alertsError
        homeAlertsUpdated.isVisible = state.alertsUpdatedAtMillis != null
        state.alertsUpdatedAtMillis?.let { fetchedAt ->
            homeAlertsUpdated.text = getString(
                R.string.home_updated,
                android.text.format.DateFormat.getTimeFormat(requireContext())
                    .format(java.util.Date(fetchedAt))
            )
        }

        cropsAdapter.submitList(state.crops.take(MAX_SECTION_ITEMS))
        homeCropsList.isVisible = state.crops.isNotEmpty()
        homeCropsProgress.isVisible = state.cropsLoading && state.crops.isEmpty()
        homeCropsEmpty.isVisible =
            state.crops.isEmpty() && !state.cropsError && !homeCropsProgress.isVisible
        homeCropsError.isVisible = state.cropsError
    }

    private fun renderToday(day: WeatherDay?) {
        with(binding) {
            if (day == null) {
                homeWeatherIcon.visibility = View.GONE
                homeTemperature.text = getString(R.string.weather_empty_value)
                homeTodayLow.text = getString(
                    R.string.home_today_low,
                    getString(R.string.weather_empty_value)
                )
                homePrecipitation.text = getString(
                    R.string.weather_precip,
                    getString(R.string.weather_empty_value),
                    getString(R.string.weather_empty_value)
                )
                homeHumidity.text = getString(
                    R.string.weather_humidity,
                    getString(R.string.weather_empty_value)
                )
                return@with
            }
            val weatherIcon = weatherIcon(day.weatherCode)
            if (weatherIcon == null) {
                homeWeatherIcon.visibility = View.GONE
            } else {
                homeWeatherIcon.setImageResource(weatherIcon.first)
                homeWeatherIcon.contentDescription = getString(weatherIcon.second)
                homeWeatherIcon.visibility = View.VISIBLE
            }
            val high = day.tempMax?.let(::format) ?: getString(R.string.weather_empty_value)
            val low = day.tempMin?.let(::format) ?: getString(R.string.weather_empty_value)
            homeTemperature.text = getString(R.string.home_temperature, high)
            homeTodayLow.text = getString(R.string.home_today_low, low)
            homePrecipitation.text = getString(
                R.string.weather_precip,
                day.precipitationMm?.let(::format) ?: getString(R.string.weather_empty_value),
                day.precipitationProbability?.let(::format) ?: getString(R.string.weather_empty_value)
            )
            homeHumidity.text = getString(
                R.string.weather_humidity,
                day.humidity?.let(::format) ?: getString(R.string.weather_empty_value)
            )
        }
    }

    private fun format(value: Double): String =
        NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            maximumFractionDigits = 1
        }.format(value)

    private fun weatherIcon(code: Int?): Pair<Int, Int>? = code?.let {
        when (it) {
            0 -> R.drawable.ic_weather_clear to R.string.weather_clear
            1, 2, 3 -> R.drawable.ic_weather_cloud to R.string.weather_partly_cloudy
            45, 48 -> R.drawable.ic_weather_fog to R.string.weather_fog
            in 51..57 -> R.drawable.ic_weather_drizzle to R.string.weather_drizzle
            in 61..67, in 80..82 -> R.drawable.ic_weather_rain to R.string.weather_rain
            in 71..77, 85, 86 -> R.drawable.ic_weather_snow to R.string.weather_snow
            in 95..99 -> R.drawable.ic_weather_thunderstorm to R.string.weather_thunderstorm
            else -> null
        }
    }

    private companion object {
        const val MAX_SECTION_ITEMS = 3
    }
}
