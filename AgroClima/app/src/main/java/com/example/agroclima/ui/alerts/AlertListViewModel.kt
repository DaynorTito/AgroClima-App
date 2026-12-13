package com.example.agroclima.ui.alerts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.AlertRepository
import com.example.agroclima.domain.model.ClimateAlert
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AlertListViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: AlertRepository
) : ViewModel() {
    val cropId: String? = savedStateHandle[CROP_ID_KEY]
    private val _state = MutableStateFlow(
        AlertListUiState(unseenOnly = savedStateHandle[UNSEEN_KEY] ?: false)
    )
    val state = _state.asStateFlow()
    private val eventChannel = Channel<AlertListEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.observeAlerts(cropId).collect { alerts ->
                _state.update { it.copy(alerts = alerts) }
            }
        }
        refresh()
    }

    fun selectUnseenOnly(value: Boolean) {
        _state.update { it.copy(unseenOnly = value) }
        savedStateHandle[UNSEEN_KEY] = value
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true, error = false) }
        viewModelScope.launch {
            when (val result = repository.refresh()) {
                is AppResult.Success ->
                    _state.update { it.copy(isLoading = false, isRefreshing = false, error = false) }
                is AppResult.Failure -> {
                    val hasCache = _state.value.alerts.isNotEmpty()
                    _state.update {
                        it.copy(isLoading = false, isRefreshing = false, error = !hasCache)
                    }
                    eventChannel.send(
                        if (hasCache) AlertListEvent.RefreshFailed
                        else AlertListEvent.GenericFailure
                    )
                }
            }
        }
    }

    fun openAlert(alert: ClimateAlert) {
        viewModelScope.launch {
            repository.markSeen(alert.id)
            eventChannel.send(AlertListEvent.OpenAlert(alert.id))
        }
    }

    data class AlertListUiState(
        val alerts: List<ClimateAlert> = emptyList(),
        val unseenOnly: Boolean = false,
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val error: Boolean = false
    ) {
        val visibleAlerts: List<ClimateAlert>
            get() = if (unseenOnly) alerts.filterNot(ClimateAlert::seen) else alerts

        val isEmpty: Boolean
            get() = !isLoading && !error && visibleAlerts.isEmpty()
    }

    sealed interface AlertListEvent {
        data object RefreshFailed : AlertListEvent
        data object GenericFailure : AlertListEvent
        data class OpenAlert(val alertId: String) : AlertListEvent
    }

    private companion object {
        const val CROP_ID_KEY = "cropId"
        const val UNSEEN_KEY = "alerts_unseen_only"
    }
}
