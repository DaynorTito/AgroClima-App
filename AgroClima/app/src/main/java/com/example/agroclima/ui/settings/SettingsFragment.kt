package com.example.agroclima.ui.settings

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.agroclima.BuildConfig
import com.example.agroclima.R
import com.example.agroclima.data.repository.ThemeMode
import com.example.agroclima.databinding.FragmentSettingsBinding
import com.example.agroclima.ui.common.appViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class SettingsFragment : Fragment(R.layout.fragment_settings) {
    private val viewModel: SettingsViewModel by viewModels {
        appViewModelFactory {
            SettingsViewModel(
                themeRepository = it.themePreferencesRepository,
                alertPreferencesRepository = it.alertPreferencesRepository,
                syncScheduler = it.preferenceSyncScheduler
            )
        }
    }

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = requireNotNull(_binding)
    private var renderingAlerts = false
    private var appliedTheme: ThemeMode? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSettingsBinding.bind(view)
        binding.settingsAppVersion.text = getString(
            R.string.settings_app_version,
            BuildConfig.VERSION_NAME
        )
        binding.settingsThemeButton.setOnClickListener { showThemePicker() }
        binding.settingsDataSourcesButton.setOnClickListener { showDataSources() }
        binding.settingsAlertsSwitch.setOnCheckedChangeListener { _, checked ->
            if (!renderingAlerts) viewModel.setAlertsEnabled(checked)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        binding.settingsThemeValue.text = getString(
                            R.string.settings_theme_value,
                            getString(state.themeMode.labelResource)
                        )
                        renderingAlerts = true
                        binding.settingsAlertsSwitch.isChecked = state.alertsEnabled
                        renderingAlerts = false
                        applyTheme(state.themeMode)
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        val message = when (event) {
                            SettingsEvent.PreferencesUpdated -> R.string.settings_prefs_updated
                            SettingsEvent.PreferenceSyncFailed -> R.string.settings_prefs_sync_failed
                            SettingsEvent.PreferenceRefreshFailed -> R.string.settings_prefs_refresh_failed
                            SettingsEvent.LocalPreferenceSaveFailed -> R.string.error_generic
                        }
                        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun showThemePicker() {
        val choices = arrayOf(
            getString(R.string.settings_theme_system),
            getString(R.string.settings_theme_light),
            getString(R.string.settings_theme_dark)
        )
        val modes = ThemeMode.entries.toTypedArray()
        val checkedIndex = modes.indexOf(viewModel.state.value.themeMode)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings_theme_select)
            .setSingleChoiceItems(choices, checkedIndex) { dialog, index ->
                modes.getOrNull(index)?.let(viewModel::setThemeMode)
                dialog.dismiss()
            }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }

    private fun showDataSources() {
        val sources = listOf(
            getString(R.string.settings_data_sources_open_meteo),
            getString(R.string.settings_data_sources_ecocrop),
            getString(R.string.settings_data_sources_map)
        ).joinToString(separator = "\n")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings_data_sources_title)
            .setMessage(sources)
            .setPositiveButton(R.string.common_accept, null)
            .show()
    }

    private fun applyTheme(mode: ThemeMode) {
        if (appliedTheme == mode) return
        appliedTheme = mode
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            }
        )
    }

    private val ThemeMode.labelResource: Int
        get() = when (this) {
            ThemeMode.SYSTEM -> R.string.settings_theme_system
            ThemeMode.LIGHT -> R.string.settings_theme_light
            ThemeMode.DARK -> R.string.settings_theme_dark
        }
}
