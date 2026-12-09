package com.example.agroclima.ui.profile

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentProfileBinding
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.ui.common.appViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ProfileFragment : Fragment(R.layout.fragment_profile) {
    private val viewModel: ProfileViewModel by viewModels {
        appViewModelFactory {
            ProfileViewModel(
                userRepository = it.userRepository,
                authRepository = it.authRepository,
                alertPreferencesRepository = it.alertPreferencesRepository,
                syncScheduler = it.preferenceSyncScheduler
            )
        }
    }

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = requireNotNull(_binding)
    private var renderingAlerts = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProfileBinding.bind(view)
        val controller = findNavController()
        binding.profileRefresh.setOnRefreshListener(viewModel::refresh)
        binding.profileEditButton.setOnClickListener {
            controller.navigate(R.id.action_profile_to_edit_profile)
        }
        binding.profileLocationButton.setOnClickListener {
            viewModel.state.value.profile?.let { profile ->
                controller.navigate(
                    R.id.action_global_location_picker,
                    Bundle().apply {
                        putString("mode", "PROFILE_CHANGE")
                        putString("initialLatitude", profile.locationLatitude.toString())
                        putString("initialLongitude", profile.locationLongitude.toString())
                    }
                )
            }
        }
        binding.profilePasswordButton.setOnClickListener {
            controller.navigate(R.id.action_profile_to_change_password)
        }
        binding.profileSettingsButton.setOnClickListener {
            controller.navigate(R.id.action_profile_to_settings)
        }
        binding.profileLogoutButton.setOnClickListener { confirmLogout() }
        binding.profileAlertsSwitch.setOnCheckedChangeListener { _, checked ->
            if (!renderingAlerts) viewModel.setAlertsEnabled(checked)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        binding.profileRefresh.isRefreshing = state.isRefreshing
                        binding.profileProgress.visibility =
                            if (state.profile == null && state.isRefreshing) View.VISIBLE else View.GONE
                        binding.profileContent.visibility =
                            if (state.profile != null) View.VISIBLE else View.GONE
                        binding.profileError.visibility =
                            if (state.error) View.VISIBLE else View.GONE
                        state.profile?.let(::renderProfile)
                        renderingAlerts = true
                        binding.profileAlertsSwitch.isChecked = state.alertsEnabled
                        renderingAlerts = false
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            ProfileEvent.CachedProfileRefreshFailed ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.profile_refresh_failed,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            ProfileEvent.AlertPreferencesRefreshFailed ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.settings_prefs_refresh_failed,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            ProfileEvent.PreferencesUpdated ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.settings_prefs_updated,
                                    Snackbar.LENGTH_SHORT
                                ).show()
                            ProfileEvent.PreferenceSyncFailed ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.settings_prefs_sync_failed,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            ProfileEvent.LocalPreferenceSaveFailed ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.error_generic,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            ProfileEvent.LoggedOut -> controller.navigate(
                                R.id.welcomeFragment,
                                null,
                                NavOptions.Builder()
                                    .setPopUpTo(controller.graph.id, true)
                                    .build()
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val entry = findNavController().currentBackStackEntry ?: return
        when (entry.savedStateHandle.remove<String>(ProfileResultKeys.RESULT)) {
            ProfileResultKeys.PROFILE_UPDATED ->
                showResult(R.string.profile_updated)
            ProfileResultKeys.PASSWORD_UPDATED ->
                showResult(R.string.profile_password_updated)
            ProfileResultKeys.LOCATION_UPDATED ->
                showResult(R.string.profile_location_updated)
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun renderProfile(profile: com.example.agroclima.domain.model.UserProfile) {
        binding.profileName.text = getString(
            R.string.profile_full_name,
            profile.firstName,
            profile.lastName
        )
        binding.profileIdentifier.text = profile.usernameEmail
        binding.profileAvatar.text = buildString {
            append(profile.firstName.firstOrNull()?.uppercaseChar() ?: ' ')
            append(profile.lastName.firstOrNull()?.uppercaseChar() ?: ' ')
        }.trim()
        binding.profileLocation.text = getString(R.string.profile_location_value, profile.displayLocation())
        binding.profileMap.render(
            PickedLocation(
                profile.locationLatitude,
                profile.locationLongitude,
                profile.city,
                profile.country
            )
        )
    }

    private fun com.example.agroclima.domain.model.UserProfile.displayLocation(): String {
        val place = listOfNotNull(city?.takeIf(String::isNotBlank), country?.takeIf(String::isNotBlank))
            .joinToString(", ")
        return place.ifBlank {
            getString(
                R.string.profile_coordinates,
                locationLatitude,
                locationLongitude
            )
        }
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.profile_logout_title)
            .setMessage(R.string.profile_logout_body)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.profile_logout) { _, _ -> viewModel.logout() }
            .show()
    }

    private fun showResult(message: Int) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }
}
