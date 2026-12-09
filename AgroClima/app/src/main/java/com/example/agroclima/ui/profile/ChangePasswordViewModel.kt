package com.example.agroclima.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.UserRepository
import com.example.agroclima.domain.validation.RegistrationValidators
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChangePasswordViewModel(
    private val userRepository: UserRepository
) : ViewModel() {
    private val _state = MutableStateFlow(ChangePasswordUiState())
    val state = _state.asStateFlow()
    private val eventChannel = Channel<ChangePasswordEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    fun onCurrentPasswordChanged(value: String) =
        _state.update { it.copy(currentPassword = value, currentPasswordError = null) }

    fun onNewPasswordChanged(value: String) =
        _state.update { it.copy(newPassword = value, newPasswordError = null, confirmationError = null) }

    fun onConfirmationChanged(value: String) =
        _state.update { it.copy(confirmation = value, confirmationError = null) }
    fun onCurrentPasswordFocusLost() = _state.update {
        it.copy(currentPasswordError = if (it.currentPassword.isEmpty()) PasswordFieldError.REQUIRED else null)
    }
    fun onNewPasswordFocusLost() = _state.update {
        it.copy(
            newPasswordError = if (RegistrationValidators.validatePassword(it.newPassword) == null) {
                null
            } else {
                PasswordFieldError.INVALID
            }
        )
    }
    fun onConfirmationFocusLost() = _state.update {
        it.copy(
            confirmationError =
                if (RegistrationValidators.validateConfirmation(it.newPassword, it.confirmation) == null) {
                    null
                } else {
                    PasswordFieldError.MISMATCH
                }
        )
    }

    fun submit() {
        val current = _state.value
        val validation = current.validate()
        _state.value = validation
        if (!validation.canSubmit) return
        _state.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            when (val result = userRepository.updatePassword(
                currentPassword = current.currentPassword,
                newPassword = current.newPassword
            )) {
                is AppResult.Success -> {
                    _state.value = ChangePasswordUiState()
                    eventChannel.send(ChangePasswordEvent.Updated)
                }
                is AppResult.Failure -> {
                    _state.update { it.copy(isSubmitting = false) }
                    when (val error = result.error) {
                        is AppError.Api -> when {
                            error.kind == ApiErrorKind.INVALID_CREDENTIALS ->
                                _state.update { it.copy(currentPasswordError = PasswordFieldError.INVALID_CURRENT) }
                            error.kind == ApiErrorKind.BUSINESS_RULE ->
                                _state.update { it.copy(newPasswordError = PasswordFieldError.SAME_AS_CURRENT) }
                            error.kind == ApiErrorKind.VALIDATION ->
                                _state.update { it.copy(newPasswordError = PasswordFieldError.INVALID) }
                            error.kind == ApiErrorKind.SESSION_EXPIRED -> Unit
                            else -> eventChannel.send(ChangePasswordEvent.Failed)
                        }
                        else -> eventChannel.send(ChangePasswordEvent.Failed)
                    }
                }
            }
        }
    }
}

data class ChangePasswordUiState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmation: String = "",
    val currentPasswordError: PasswordFieldError? = null,
    val newPasswordError: PasswordFieldError? = null,
    val confirmationError: PasswordFieldError? = null,
    val isSubmitting: Boolean = false
) {
    val canSubmit: Boolean
        get() = currentPassword.isNotEmpty() &&
            RegistrationValidators.validatePassword(newPassword) == null &&
            RegistrationValidators.validateConfirmation(newPassword, confirmation) == null &&
            !isSubmitting

    fun validate(): ChangePasswordUiState = copy(
        currentPasswordError = if (currentPassword.isEmpty()) PasswordFieldError.REQUIRED else null,
        newPasswordError = if (RegistrationValidators.validatePassword(newPassword) == null) {
            null
        } else {
            PasswordFieldError.INVALID
        },
        confirmationError = if (
            RegistrationValidators.validateConfirmation(newPassword, confirmation) == null
        ) null else PasswordFieldError.MISMATCH
    )
}

enum class PasswordFieldError {
    REQUIRED,
    INVALID_CURRENT,
    INVALID,
    SAME_AS_CURRENT,
    MISMATCH
}

sealed interface ChangePasswordEvent {
    data object Updated : ChangePasswordEvent
    data object Failed : ChangePasswordEvent
}
