package com.example.agroclima.ui.alerts

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentAlertsListBinding
import com.example.agroclima.domain.model.ClimateAlert
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.example.agroclima.ui.crop.CropDetailsTabContent
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.util.Date

class AlertListFragment : Fragment(R.layout.fragment_alerts_list), CropDetailsTabContent {
    private var _binding: FragmentAlertsListBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: AlertListViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            AlertListViewModel(savedState, container.alertRepository)
        }
    }
    private val adapter = AlertListAdapter(::onAlertSelected)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentAlertsListBinding.bind(view)
        binding.alertsList.layoutManager = LinearLayoutManager(requireContext())
        binding.alertsList.adapter = adapter
        binding.alertsRefresh.setOnRefreshListener { refreshTab() }
        binding.alertsRetry.setOnClickListener { refreshTab() }
        binding.alertsFilterGroup.visibility =
            if (viewModel.cropId == null) View.VISIBLE else View.GONE
        binding.alertsFilterGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                viewModel.selectUnseenOnly(checkedId == R.id.alerts_filter_unseen)
            }
        }
        observeState()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    override fun refreshTab() = viewModel.refresh()

    private fun onAlertSelected(alert: ClimateAlert) {
        viewModel.openAlert(alert)
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            AlertListViewModel.AlertListEvent.RefreshFailed ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.msg_refresh_failed_cached,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            AlertListViewModel.AlertListEvent.GenericFailure ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.error_generic,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            is AlertListViewModel.AlertListEvent.OpenAlert ->
                                findNavController().navigate(
                                    AlertListFragmentDirections.actionGlobalAlertDetails(
                                        event.alertId
                                    )
                                )
                        }
                    }
                }
            }
        }
    }

    private fun render(state: AlertListViewModel.AlertListUiState) = with(binding) {
        alertsRefresh.isRefreshing = state.isRefreshing
        val filterButton = if (state.unseenOnly) {
            R.id.alerts_filter_unseen
        } else {
            R.id.alerts_filter_all
        }
        if (alertsFilterGroup.checkedButtonId != filterButton) {
            alertsFilterGroup.check(filterButton)
        }
        adapter.submitList(state.visibleAlerts)
        alertsList.visibility = if (state.visibleAlerts.isEmpty()) View.GONE else View.VISIBLE
        alertsEmpty.visibility = if (state.isEmpty) View.VISIBLE else View.GONE
        alertsEmptyText.setText(
            if (viewModel.cropId == null) R.string.alerts_empty
            else R.string.alert_crop_empty
        )
        alertsProgress.visibility =
            if (state.isLoading && state.alerts.isEmpty()) View.VISIBLE else View.GONE
        alertsError.visibility =
            if (state.error && state.alerts.isEmpty()) View.VISIBLE else View.GONE
        alertsRetry.visibility =
            if (state.error && state.alerts.isEmpty()) View.VISIBLE else View.GONE
        val latestFetch = state.alerts.maxOfOrNull(ClimateAlert::fetchedAtMillis)
        alertsUpdated.visibility =
            if (latestFetch != null && state.alerts.isNotEmpty()) View.VISIBLE else View.GONE
        if (latestFetch != null) {
            alertsUpdated.text = getString(
                R.string.label_updated,
                android.text.format.DateFormat.getTimeFormat(requireContext())
                    .format(Date(latestFetch))
            )
        }
    }

    companion object {
        fun newInstance(cropId: String) = AlertListFragment().apply {
            arguments = Bundle().apply { putString(ARG_CROP_ID, cropId) }
        }

        private const val ARG_CROP_ID = "cropId"
    }
}
