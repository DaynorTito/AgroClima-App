package com.example.agroclima.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.AuthRepository
import com.example.agroclima.data.repository.UserRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class SplashViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {
    private val eventChannel = Channel<SplashEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()
    private var started = false

    fun start() {
        if (started) return
        started = true
        viewModelScope.launch {
            val decision = coroutineScope {
                val minimumDisplay = async { delay(MINIMUM_DISPLAY_MILLIS) }
                val sessionCheck = async { checkSession() }
                sessionCheck.await().also { minimumDisplay.await() }
            }
            if (decision.showError) {
                eventChannel.send(SplashEvent.ShowError)
            }
            eventChannel.send(
                if (decision.openHome) {
                    SplashEvent.OpenHome
                } else {
                    SplashEvent.OpenWelcome(decision.sessionExpired)
                }
            )
        }
    }

    private suspend fun checkSession(): Decision {
        when (val tokenResult = authRepository.hasToken()) {
            is AppResult.Failure -> return Decision(openHome = false, showError = true)
            is AppResult.Success ->
                if (!tokenResult.data) return Decision(openHome = false)
        }

        return when (val result = userRepository.refreshProfile()) {
            is AppResult.Success -> Decision(openHome = true)
            is AppResult.Failure -> when (val error = result.error) {
                AppError.Network -> Decision(openHome = true)
                is AppError.Api -> when {
                    error.status == UNAUTHORIZED_STATUS &&
                        (error.code == SESSION_EXPIRED_CODE ||
                            error.code == UNAUTHORIZED_CODE ||
                            error.code == null) ->
                        Decision(openHome = false, sessionExpired = true)
                    error.status in SERVER_ERROR_RANGE ->
                        Decision(openHome = true)
                    else -> Decision(openHome = true, showError = true)
                }
                is AppError.Unexpected -> Decision(openHome = true, showError = true)
            }
        }
    }

    private data class Decision(
        val openHome: Boolean,
        val showError: Boolean = false,
        val sessionExpired: Boolean = false
    )

    private companion object {
        const val MINIMUM_DISPLAY_MILLIS = 1_000L
        const val UNAUTHORIZED_STATUS = 401
        const val SESSION_EXPIRED_CODE = "SESSION_EXPIRED"
        const val UNAUTHORIZED_CODE = "UNAUTHORIZED"
        val SERVER_ERROR_RANGE = 500..599
    }
}

sealed interface SplashEvent {
    data object OpenHome : SplashEvent
    data class OpenWelcome(val sessionExpired: Boolean) : SplashEvent
    data object ShowError : SplashEvent
}
