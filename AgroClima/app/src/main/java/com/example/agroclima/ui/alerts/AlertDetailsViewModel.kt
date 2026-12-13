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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AlertDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: AlertRepository
) : ViewModel() {
    val alertId: String = requireNotNull(savedStateHandle[ALERT_ID_KEY]) {
        "Alert details require an alert id."
    }

    private val _state = MutableStateFlow(AlertDetailsUiState())
    val state = _state.asStateFlow()
    private val eventChannel = Channel<AlertDetailsEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.observeAlert(alertId).collect { alert ->
                _state.update {
                    it.copy(
                        alert = alert,
                        isLoading = if (alert != null) false else it.isLoading
                    )
                }
                if (alert != null && !alert.seen) repository.markSeen(alert.id)
            }
        }
        loadFromCacheOrRefresh()
    }

    fun retry() {
        loadFromCacheOrRefresh()
    }

    private fun loadFromCacheOrRefresh() {
        if (_state.value.isRefreshing) return
        _state.value = _state.value.copy(
            isLoading = true,
            isRefreshing = true,
            error = false
        )
        viewModelScope.launch {
            val cached = repository.observeAlert(alertId).first()
            if (cached != null) {
                if (!cached.seen) repository.markSeen(cached.id)
                _state.value = AlertDetailsUiState(alert = cached, isLoading = false)
                return@launch
            }
            when (val result = repository.refresh()) {
                is AppResult.Success -> {
                    val loaded = repository.observeAlert(alertId).first()
                    if (loaded == null) {
                        _state.value = AlertDetailsUiState(isLoading = false, error = true)
                        eventChannel.send(AlertDetailsEvent.NotFound)
                    } else {
                        if (!loaded.seen) repository.markSeen(alertId)
                        _state.value = AlertDetailsUiState(alert = loaded, isLoading = false)
                    }
                }
                is AppResult.Failure -> {
                    _state.value = AlertDetailsUiState(isLoading = false, error = true)
                    eventChannel.send(AlertDetailsEvent.GenericFailure)
                }
            }
        }
    }

    data class AlertDetailsUiState(
        val alert: ClimateAlert? = null,
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val error: Boolean = false
    )

    sealed interface AlertDetailsEvent {
        data object NotFound : AlertDetailsEvent
        data object GenericFailure : AlertDetailsEvent
    }

    private companion object {
        const val ALERT_ID_KEY = "alertId"
    }
}
