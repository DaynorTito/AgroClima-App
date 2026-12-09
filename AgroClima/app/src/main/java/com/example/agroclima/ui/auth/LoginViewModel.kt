package com.example.agroclima.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.R
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.data.repository.AuthRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state = _state.asStateFlow()
    private val eventChannel = Channel<LoginEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    fun setInitialIdentifier(identifier: String) {
        if (_state.value.identifier.isEmpty() && identifier.isNotEmpty()) {
            _state.update { it.copy(identifier = identifier) }
        }
    }

    fun onIdentifierChanged(value: String) {
        _state.update {
            it.copy(
                identifier = value,
                fieldErrors = it.fieldErrors - LoginField.Identifier,
                formError = null
            )
        }
    }

    fun onPasswordChanged(value: String) {
        _state.update {
            it.copy(
                password = value,
                fieldErrors = it.fieldErrors - LoginField.Password,
                formError = null
            )
        }
    }

    fun onFieldBlur(field: LoginField) {
        val current = _state.value
        val error = when (field) {
            LoginField.Identifier ->
                if (current.identifier.trim().isEmpty()) R.string.login_identifier_required else null
            LoginField.Password ->
                if (current.password.isEmpty()) R.string.login_password_required else null
        }
        _state.update {
            it.copy(fieldErrors = if (error == null) {
                it.fieldErrors - field
            } else {
                it.fieldErrors + (field to LoginFieldError.Resource(error))
            })
        }
    }

    fun submit() {
        val current = _state.value
        if (current.isSubmitting) return

        val errors = buildMap {
            if (current.identifier.trim().isEmpty()) {
                put(
                    LoginField.Identifier,
                    LoginFieldError.Resource(R.string.login_identifier_required)
                )
            }
            if (current.password.isEmpty()) {
                put(
                    LoginField.Password,
                    LoginFieldError.Resource(R.string.login_password_required)
                )
            }
        }
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }

        _state.update { it.copy(isSubmitting = true, fieldErrors = emptyMap(), formError = null) }
        viewModelScope.launch {
            when (val result = authRepository.login(current.identifier.trim(), current.password)) {
                is AppResult.Success -> eventChannel.send(LoginEvent.Authenticated)
                is AppResult.Failure -> handleFailure(result.error)
            }
            _state.update { it.copy(isSubmitting = false) }
        }
    }

    private suspend fun handleFailure(error: AppError) {
        when (error) {
            AppError.Network -> eventChannel.send(LoginEvent.ShowErrorDialog)
            is AppError.Unexpected -> eventChannel.send(LoginEvent.ShowErrorDialog)
            is AppError.Api -> when (error.kind) {
                ApiErrorKind.INVALID_CREDENTIALS ->
                    _state.update { it.copy(formError = R.string.login_error_credentials) }
                ApiErrorKind.VALIDATION -> {
                    val mapped = error.details.mapNotNull { issue ->
                        val field = when (issue.field) {
                            "usernameEmail" -> LoginField.Identifier
                            "password" -> LoginField.Password
                            else -> null
                        }
                        field?.let { it to LoginFieldError.Server(issue.issue) }
                    }.toMap()
                    if (mapped.isEmpty() || mapped.size != error.details.size) {
                        eventChannel.send(LoginEvent.ShowErrorDialog)
                    }
                    _state.update { it.copy(fieldErrors = mapped) }
                }
                ApiErrorKind.RATE_LIMITED -> eventChannel.send(LoginEvent.ShowRateLimit)
                else -> eventChannel.send(LoginEvent.ShowErrorDialog)
            }
        }
    }
}

enum class LoginField {
    Identifier,
    Password
}

sealed interface LoginFieldError {
    data class Resource(@param:StringRes val resourceId: Int) : LoginFieldError
    data class Server(val message: String) : LoginFieldError
}

data class LoginUiState(
    val identifier: String = "",
    val password: String = "",
    val fieldErrors: Map<LoginField, LoginFieldError> = emptyMap(),
    @param:StringRes val formError: Int? = null,
    val isSubmitting: Boolean = false
) {
    val canSubmit: Boolean
        get() = identifier.trim().isNotEmpty() && password.isNotEmpty() && !isSubmitting
}

sealed interface LoginEvent {
    data object Authenticated : LoginEvent
    data object ShowErrorDialog : LoginEvent
    data object ShowRateLimit : LoginEvent
}
