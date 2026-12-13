package com.example.agroclima.ui.location

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.agroclima.R
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.data.location.PlaceSuggestion
import com.example.agroclima.databinding.FragmentLocationPickerBinding
import com.example.agroclima.domain.location.LocationConfirmHandler
import com.example.agroclima.domain.location.LocationConfirmResult
import com.example.agroclima.domain.location.LocationPickerMode
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.ui.auth.register.RegistrationViewModel
import com.example.agroclima.ui.common.appContainer
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.example.agroclima.ui.common.appViewModelFactory
import com.example.agroclima.ui.map.AgroMapView
import com.example.agroclima.ui.profile.ProfileResultKeys
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.util.Locale

class LocationPickerFragment : Fragment(R.layout.fragment_location_picker) {
    private val registrationViewModel: RegistrationViewModel by navGraphViewModels(
        R.id.registration_graph
    ) {
        appViewModelFactory { RegistrationViewModel(it.registrationRepository) }
    }

    private val viewModel: LocationPickerViewModel by viewModels {
        val modeName = arguments?.getString(ARG_MODE) ?: LocationPickerMode.REGISTER.name
        val mode = LocationPickerMode.entries.firstOrNull { it.name == modeName }
            ?: error("Unsupported location picker mode: $modeName")
        val handler = when (mode) {
            LocationPickerMode.REGISTER -> registrationViewModel
            LocationPickerMode.CROP_PICK -> LocationConfirmHandler {
                LocationConfirmResult.Done
            }
            LocationPickerMode.PROFILE_CHANGE -> LocationConfirmHandler {
                when (val result = appContainer.userRepository.updateLocation(it)) {
                    is com.example.agroclima.core.result.AppResult.Success ->
                        LocationConfirmResult.Done
                    is com.example.agroclima.core.result.AppResult.Failure ->
                        LocationConfirmResult.Failed(result.error)
                }
            }
        }
        appSavedStateViewModelFactory { container, savedStateHandle ->
            LocationPickerViewModel(
                savedStateHandle = savedStateHandle,
                mode = mode,
                placeSearchRepository = container.placeSearchRepository,
                deviceLocationProvider = container.deviceLocationProvider,
                confirmHandler = handler,
                initialLatitude = arguments?.getString(ARG_INITIAL_LATITUDE)?.toDoubleOrNull(),
                initialLongitude = arguments?.getString(ARG_INITIAL_LONGITUDE)?.toDoubleOrNull(),
                forecastRepository = container.forecastRepository
            )
        }
    }

    private var mapView: AgroMapView? = null
    private val locationPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            viewModel.onLocationPermissionResult(granted)
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentLocationPickerBinding.bind(view)
        val controller = findNavController()
        val map = AgroMapView(requireContext(), binding.mapContainer)
        map.onCreate(savedInstanceState)
        mapView = map
        map.initialize(
            initialCamera = viewModel.state.value.camera,
            initialLocation = viewModel.state.value.selectedLocation,
            interactive = true,
            onMapTap = viewModel::onMapTapped,
            onCameraChanged = viewModel::onCameraChanged
        )

        val adapter = ArrayAdapter<PlaceSuggestion>(
            requireContext(),
            android.R.layout.simple_list_item_1,
            mutableListOf()
        )
        binding.searchInput.setAdapter(adapter)
        binding.searchInput.threshold = 1
        binding.searchInput.setText(viewModel.state.value.searchText, false)
        binding.searchInput.doAfterTextChanged {
            viewModel.onSearchTextChanged(it?.toString().orEmpty())
        }
        binding.searchInput.setOnItemClickListener { _, _, position, _ ->
            adapter.getItem(position)?.let(viewModel::onSuggestionSelected)
        }
        binding.zoomInButton.setOnClickListener { map.zoomIn() }
        binding.zoomOutButton.setOnClickListener { map.zoomOut() }
        binding.currentLocationButton.setOnClickListener {
            viewModel.onUseCurrentLocation(hasLocationPermission())
        }
        binding.confirmButton.setOnClickListener { viewModel.confirm() }
        binding.confirmButton.setText(
            when (viewModel.mode) {
                LocationPickerMode.REGISTER -> R.string.location_confirm_register
                LocationPickerMode.CROP_PICK -> R.string.location_confirm_crop
                LocationPickerMode.PROFILE_CHANGE -> R.string.location_confirm_profile
            }
        )

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        if (binding.searchInput.text?.toString() != state.searchText) {
                            binding.searchInput.setText(state.searchText, false)
                        }
                        binding.searchHelper.isVisible =
                            !state.searchAvailable || state.searchError ||
                                state.searchText.length < 2
                        binding.searchInput.isEnabled = state.searchAvailable
                        binding.searchHelper.setText(
                            when {
                                !state.searchAvailable -> R.string.location_search_unavailable
                                state.searchError -> R.string.location_search_failed
                                else -> R.string.location_search_minimum
                            }
                        )
                        binding.searchProgress.isVisible = state.isSearching
                        binding.currentLocationProgress.isVisible = state.isFindingLocation
                        binding.currentLocationButton.isEnabled = !state.isFindingLocation
                        binding.confirmProgress.isVisible = state.isConfirming
                        binding.confirmButton.isEnabled = state.canConfirm
                        val location = state.selectedLocation
                        binding.selectedLocation.text = getString(
                            R.string.location_selected,
                            location?.displayName() ?: getString(R.string.location_not_selected)
                        )
                        adapter.clear()
                        adapter.addAll(state.suggestions)
                        if (state.suggestions.isNotEmpty()) {
                            binding.searchInput.showDropDown()
                        }
                        map.updateSelection(location)
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            LocationPickerEvent.RequestLocationPermission ->
                                locationPermissionRequest.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            LocationPickerEvent.LocationUnavailable ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.location_permission_denied,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            LocationPickerEvent.InvalidLocation ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.location_invalid,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            LocationPickerEvent.ShowGenericError ->
                                showGenericError()
                            is LocationPickerEvent.CameraMoved ->
                                map.moveCamera(event.camera)
                            is LocationPickerEvent.Confirmed ->
                                handleConfirmed(controller, event.location)
                            is LocationPickerEvent.ConfirmationFailed ->
                                handleConfirmationFailure(event.error, controller)
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        mapView?.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView?.onResume()
    }

    override fun onPause() {
        mapView?.onPause()
        super.onPause()
    }

    override fun onStop() {
        mapView?.onStop()
        super.onStop()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView?.onLowMemory()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        mapView?.onSaveInstanceState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        mapView?.onDestroy()
        mapView = null
        super.onDestroyView()
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

    private fun handleConfirmed(
        controller: androidx.navigation.NavController,
        location: PickedLocation
    ) {
        when (viewModel.mode) {
            LocationPickerMode.REGISTER -> {
                val identifier = registrationViewModel.state.value.completedIdentifier
                if (identifier.isNullOrBlank()) {
                    showGenericError()
                    return
                }
                registrationViewModel.clearCompletedRegistration()
                controller.navigate(
                    R.id.action_location_to_login,
                    Bundle().apply {
                        putString(ARG_PREFILL_IDENTIFIER, identifier)
                        putBoolean(ARG_ACCOUNT_CREATED, true)
                    },
                    NavOptions.Builder()
                        .setPopUpTo(R.id.welcomeFragment, false)
                        .setLaunchSingleTop(true)
                        .build()
                )
            }
            LocationPickerMode.CROP_PICK -> {
                val previousEntry = controller.previousBackStackEntry
                    ?: error("Crop location picker has no caller destination.")
                previousEntry.savedStateHandle[PickedLocation.RESULT_KEY] = location
                controller.popBackStack()
            }
            LocationPickerMode.PROFILE_CHANGE -> {
                controller.previousBackStackEntry?.savedStateHandle?.set(
                    ProfileResultKeys.RESULT,
                    ProfileResultKeys.LOCATION_UPDATED
                )
                controller.popBackStack()
            }
        }
    }

    private fun handleConfirmationFailure(
        error: AppError,
        controller: androidx.navigation.NavController
    ) {
        val apiError = error as? AppError.Api
        when {
            apiError?.kind == ApiErrorKind.CONFLICT -> {
                MaterialAlertDialogBuilder(requireContext())
                    .setMessage(R.string.register_conflict)
                    .setPositiveButton(R.string.common_accept) { _, _ ->
                        controller.popBackStack()
                    }
                    .show()
            }
            apiError?.kind == ApiErrorKind.VALIDATION -> {
                val hasUnmappedIssue = apiError.details.isEmpty() ||
                    apiError.details.any { issue ->
                        issue.field !in setOf(
                            "firstName",
                            "lastName",
                            "usernameEmail",
                            "password"
                        )
                    }
                controller.popBackStack()
                if (hasUnmappedIssue) showGenericError()
            }
            else -> showGenericError()
        }
    }

    private fun showGenericError() {
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(R.string.error_generic)
            .setPositiveButton(R.string.common_accept, null)
            .show()
    }

    private fun PickedLocation.displayName(): String =
        listOfNotNull(city, country)
            .filter(String::isNotBlank)
            .distinct()
            .joinToString(", ")
            .ifBlank {
                String.format(
                    Locale.US,
                    getString(R.string.location_coordinates),
                    latitude,
                    longitude
                )
            }

    private companion object {
        const val ARG_MODE = "mode"
        const val ARG_INITIAL_LATITUDE = "initialLatitude"
        const val ARG_INITIAL_LONGITUDE = "initialLongitude"
        const val ARG_PREFILL_IDENTIFIER = "prefillIdentifier"
        const val ARG_ACCOUNT_CREATED = "accountCreated"
    }
}
