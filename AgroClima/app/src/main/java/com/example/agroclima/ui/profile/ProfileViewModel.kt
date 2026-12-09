package com.example.agroclima.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.AlertPreferencesRepository
import com.example.agroclima.data.repository.AuthRepository
import com.example.agroclima.data.repository.UserRepository
import com.example.agroclima.data.work.PreferenceSyncScheduler
import com.example.agroclima.domain.model.UserProfile
import com.example.agroclima.ui.settings.NotificationPermissionHandler
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

class ProfileViewModel(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val alertPreferencesRepository: AlertPreferencesRepository,
    private val syncScheduler: PreferenceSyncScheduler,
    private val notificationPermissionHandler: NotificationPermissionHandler =
        NotificationPermissionHandler { }
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state = _state.asStateFlow()
    private val eventChannel = Channel<ProfileEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            userRepository.observeProfile().collect { profile ->
                _state.update { it.copy(profile = profile) }
            }
        }
        viewModelScope.launch {
            alertPreferencesRepository.observeAlertsEnabled().collect { enabled ->
                _state.update { it.copy(alertsEnabled = enabled) }
            }
        }
        refresh()
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true, error = false) }
            val profileResult = userRepository.refreshProfile()
            val cached = userRepository.hasCachedProfile()
            _state.update { it.copy(isRefreshing = false, error = profileResult is AppResult.Failure && !cached) }
            if (profileResult is AppResult.Failure) {
                if (cached) eventChannel.send(ProfileEvent.CachedProfileRefreshFailed)
            }

            when (alertPreferencesRepository.refreshFromServerIfClean()) {
                is AppResult.Success -> Unit
                is AppResult.Failure -> eventChannel.send(ProfileEvent.AlertPreferencesRefreshFailed)
            }
        }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try {
                alertPreferencesRepository.setAlertsEnabled(enabled)
            } catch (exception: IOException) {
                eventChannel.send(ProfileEvent.LocalPreferenceSaveFailed)
                return@launch
            }
            if (enabled) notificationPermissionHandler.requestIfNeeded()
            when (alertPreferencesRepository.syncAlertsEnabled()) {
                is AppResult.Success -> {
                    if (alertPreferencesRepository.isDirty()) {
                        syncScheduler.enqueue()
                        eventChannel.send(ProfileEvent.PreferenceSyncFailed)
                    } else {
                        eventChannel.send(ProfileEvent.PreferencesUpdated)
                    }
                }
                is AppResult.Failure -> {
                    syncScheduler.enqueue()
                    eventChannel.send(ProfileEvent.PreferenceSyncFailed)
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            eventChannel.send(ProfileEvent.LoggedOut)
        }
    }
}

data class ProfileUiState(
    val profile: UserProfile? = null,
    val alertsEnabled: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: Boolean = false
)

sealed interface ProfileEvent {
    data object CachedProfileRefreshFailed : ProfileEvent
    data object AlertPreferencesRefreshFailed : ProfileEvent
    data object PreferencesUpdated : ProfileEvent
    data object PreferenceSyncFailed : ProfileEvent
    data object LocalPreferenceSaveFailed : ProfileEvent
    data object LoggedOut : ProfileEvent
}
