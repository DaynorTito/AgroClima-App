package com.example.agroclima.ui.weather

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentForecastTabBinding
import com.example.agroclima.domain.model.WeatherBlockState
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.example.agroclima.ui.crop.CropDetailsTabContent
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ForecastTabFragment : Fragment(R.layout.fragment_forecast_tab), CropDetailsTabContent {
    private var _binding: FragmentForecastTabBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: ForecastTabViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            ForecastTabViewModel(savedState, container.forecastRepository)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentForecastTabBinding.bind(view)
        binding.forecastRefresh.setOnRefreshListener { refreshTab() }
        binding.forecastRefresh.setOnChildScrollUpCallback { _, _ ->
            binding.forecastContent.canScrollVertically(-1)
        }
        binding.forecastRetry.setOnClickListener { refreshTab() }
        binding.forecastWeatherBlock.onModeChanged = viewModel::selectMode
        observeState()
    }

    override fun onDestroyView() {
        binding.forecastRefresh.setOnChildScrollUpCallback(null)
        _binding = null
        super.onDestroyView()
    }

    override fun refreshTab() = viewModel.refresh()

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            ForecastTabViewModel.ForecastTabEvent.RefreshFailed ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.msg_refresh_failed_cached,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            ForecastTabViewModel.ForecastTabEvent.Forbidden ->
                                showError(R.string.error_forbidden, close = true)
                            ForecastTabViewModel.ForecastTabEvent.NotFound ->
                                showError(R.string.error_not_found, close = true)
                            ForecastTabViewModel.ForecastTabEvent.GenericFailure ->
                                showError(R.string.error_generic, close = false)
                        }
                    }
                }
            }
        }
    }

    private fun render(state: ForecastTabViewModel.ForecastTabUiState) = with(binding) {
        forecastRefresh.isRefreshing = state.isRefreshing
        forecastProgress.visibility = if (state.isLoading && state.forecast == null) {
            View.VISIBLE
        } else {
            View.GONE
        }
        forecastError.visibility =
            if (state.error && state.forecast == null) View.VISIBLE else View.GONE
        forecastRetry.visibility =
            if (state.error && state.forecast == null) View.VISIBLE else View.GONE
        forecastContent.visibility =
            if (state.forecast == null) View.GONE else View.VISIBLE
        forecastWeatherBlock.render(
            WeatherBlockState(
                forecast = state.forecast,
                mode = state.mode
            )
        )
    }

    private fun showError(message: Int, close: Boolean) {
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(message)
            .setPositiveButton(R.string.common_accept) { _, _ ->
                if (close) findNavController().popBackStack()
            }
            .show()
    }

    companion object {
        fun newInstance(cropId: String) = ForecastTabFragment().apply {
            arguments = Bundle().apply { putString(ARG_CROP_ID, cropId) }
        }

        private const val ARG_CROP_ID = "cropId"
    }
}
