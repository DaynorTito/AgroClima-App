package com.example.agroclima.ui.alerts

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentAlertDetailsBinding
import com.example.agroclima.domain.model.ClimateAlert
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class AlertDetailsFragment : Fragment(R.layout.fragment_alert_details) {
    private var _binding: FragmentAlertDetailsBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: AlertDetailsViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            AlertDetailsViewModel(savedState, container.alertRepository)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentAlertDetailsBinding.bind(view)
        binding.alertDetailsRetry.setOnClickListener { viewModel.retry() }
        binding.alertGoToCrop.setOnClickListener { openCrop() }
        binding.alertDetailCrop.setOnClickListener { openCrop() }
        observeState()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            AlertDetailsViewModel.AlertDetailsEvent.NotFound ->
                                MaterialAlertDialogBuilder(requireContext())
                                    .setMessage(R.string.error_not_found)
                                    .setPositiveButton(R.string.common_accept, null)
                                    .show()
                            AlertDetailsViewModel.AlertDetailsEvent.GenericFailure ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.error_generic,
                                    Snackbar.LENGTH_LONG
                                ).show()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: AlertDetailsViewModel.AlertDetailsUiState) = with(binding) {
        alertDetailsProgress.visibility =
            if (state.isLoading && state.alert == null) View.VISIBLE else View.GONE
        alertDetailsContent.visibility = if (state.alert == null) View.GONE else View.VISIBLE
        alertDetailsError.visibility =
            if (state.error && state.alert == null) View.VISIBLE else View.GONE
        alertDetailsRetry.visibility =
            if (state.error && state.alert == null) View.VISIBLE else View.GONE
        state.alert?.let(::renderAlert)
    }

    private fun renderAlert(alert: ClimateAlert) = with(binding) {
        alertDetailTitle.setText(AlertPresentation.titleResource(alert))
        alertDetailSeverity.text = getString(AlertPresentation.severityResource())
        alertDetailSeverity.setChipIconResource(R.drawable.ic_warning)
        alertDetailCrop.text = alert.cropName
        alertDetailPlant.text = alert.plantName
        alertDetailDate.text = alert.date.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
        )
        alertDetailMessage.text = AlertPresentation.description(requireContext(), alert)
        val numberFormat = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            maximumFractionDigits = 1
        }
        alertDetailDetected.text = getString(
            R.string.alert_detected,
            numberFormat.format(alert.observed),
            numberFormat.format(alert.limit),
            alert.unit
        )
        alertDetailCreated.text = getString(
            R.string.alert_created,
            android.text.format.DateUtils.getRelativeTimeSpanString(
                requireContext(),
                alert.generatedAt.toEpochMilli()
            )
        )
        alertDetailCrop.contentDescription = getString(
            R.string.alert_crop_accessibility,
            alert.cropName
        )
    }

    private fun openCrop() {
        val alert = viewModel.state.value.alert ?: return
        findNavController().navigate(
            AlertDetailsFragmentDirections.actionAlertDetailsToCropDetails(
                alert.cropId,
                "ADVICE",
                false
            )
        )
    }
}
