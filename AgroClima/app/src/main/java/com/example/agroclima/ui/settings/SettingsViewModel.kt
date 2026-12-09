package com.example.agroclima.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.AlertPreferencesRepository
import com.example.agroclima.data.repository.ThemeMode
import com.example.agroclima.data.repository.ThemePreferencesRepository
import com.example.agroclima.data.work.PreferenceSyncScheduler
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

class SettingsViewModel(
    private val themeRepository: ThemePreferencesRepository,
    private val alertPreferencesRepository: AlertPreferencesRepository,
    private val syncScheduler: PreferenceSyncScheduler,
    private val notificationPermissionHandler: NotificationPermissionHandler =
        NotificationPermissionHandler { }
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state = _state.asStateFlow()
    private val eventChannel = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            themeRepository.themeMode.collect { mode ->
                _state.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            alertPreferencesRepository.observeAlertsEnabled().collect { enabled ->
                _state.update { it.copy(alertsEnabled = enabled) }
            }
        }
        refreshAlertPreference()
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            try {
                themeRepository.setThemeMode(mode)
            } catch (exception: IOException) {
                eventChannel.send(SettingsEvent.LocalPreferenceSaveFailed)
            }
        }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try {
                alertPreferencesRepository.setAlertsEnabled(enabled)
            } catch (exception: IOException) {
                eventChannel.send(SettingsEvent.LocalPreferenceSaveFailed)
                return@launch
            }
            if (enabled) notificationPermissionHandler.requestIfNeeded()
            when (alertPreferencesRepository.syncAlertsEnabled()) {
                is AppResult.Success -> {
                    if (alertPreferencesRepository.isDirty()) {
                        syncScheduler.enqueue()
                        eventChannel.send(SettingsEvent.PreferenceSyncFailed)
                    } else {
                        eventChannel.send(SettingsEvent.PreferencesUpdated)
                    }
                }
                is AppResult.Failure -> {
                    syncScheduler.enqueue()
                    eventChannel.send(SettingsEvent.PreferenceSyncFailed)
                }
            }
        }
    }

    private fun refreshAlertPreference() {
        viewModelScope.launch {
            when (val result = alertPreferencesRepository.refreshFromServerIfClean()) {
                is AppResult.Success -> Unit
                is AppResult.Failure -> eventChannel.send(SettingsEvent.PreferenceRefreshFailed)
            }
        }
    }
}

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val alertsEnabled: Boolean = true
)

sealed interface SettingsEvent {
    data object PreferencesUpdated : SettingsEvent
    data object PreferenceSyncFailed : SettingsEvent
    data object PreferenceRefreshFailed : SettingsEvent
    data object LocalPreferenceSaveFailed : SettingsEvent
}

fun interface NotificationPermissionHandler {
    suspend fun requestIfNeeded()
}
