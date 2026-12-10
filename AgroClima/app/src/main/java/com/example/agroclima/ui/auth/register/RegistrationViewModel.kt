package com.example.agroclima.ui.auth.register

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.R
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.data.repository.RegistrationRepository
import com.example.agroclima.domain.location.LocationConfirmHandler
import com.example.agroclima.domain.location.LocationConfirmResult
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.RegistrationData
import com.example.agroclima.domain.validation.RegistrationValidationError
import com.example.agroclima.domain.validation.RegistrationValidators
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RegistrationViewModel(
    private val registrationRepository: RegistrationRepository
) : ViewModel(), LocationConfirmHandler {
    private val _state = MutableStateFlow(RegistrationUiState())
    val state = _state.asStateFlow()
    private val eventChannel = Channel<RegistrationEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    fun onFieldChanged(field: RegistrationField, value: String) {
        _state.update { current ->
            when (field) {
                RegistrationField.FirstName ->
                    current.copy(firstName = value, fieldErrors = current.fieldErrors - field)
                RegistrationField.LastName ->
                    current.copy(lastName = value, fieldErrors = current.fieldErrors - field)
                RegistrationField.Identifier ->
                    current.copy(identifier = value, fieldErrors = current.fieldErrors - field)
                RegistrationField.Password ->
                    current.copy(
                        password = value,
                        fieldErrors = current.fieldErrors - field - RegistrationField.Confirmation
                    )
                RegistrationField.Confirmation ->
                    current.copy(confirmation = value, fieldErrors = current.fieldErrors - field)
            }
        }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        _state.update { it.copy(alerts = enabled) }
    }

    fun onFieldBlur(field: RegistrationField) {
        val error = validateField(field, _state.value)
        _state.update { current ->
            current.copy(
                fieldErrors = if (error == null) {
                    current.fieldErrors - field
                } else {
                    current.fieldErrors + (field to RegistrationFieldError.Resource(error))
                }
            )
        }
    }

    fun continueToLocation() {
        val current = _state.value
        val errors = RegistrationField.entries.mapNotNull { field ->
            validateField(field, current)?.let { field to RegistrationFieldError.Resource(it) }
        }.toMap()
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }
        if (_state.value.isOpeningLocation) return
        _state.update {
            it.copy(isOpeningLocation = true, fieldErrors = emptyMap())
        }
        viewModelScope.launch { eventChannel.send(RegistrationEvent.OpenLocation) }
    }

    fun onLocationPickerReturned() {
        _state.update { it.copy(isOpeningLocation = false) }
    }

    override suspend fun confirm(location: PickedLocation): LocationConfirmResult {
        val current = _state.value
        if (current.isSubmitting) {
            return LocationConfirmResult.Failed(
                AppError.Unexpected(
                    IllegalStateException("Registration submission is already in progress.")
                )
            )
        }
        if (!current.isFormValid) {
            return LocationConfirmResult.Failed(
                AppError.Unexpected(IllegalStateException("Registration form is invalid."))
            )
        }

        _state.update { it.copy(isSubmitting = true, fieldErrors = emptyMap()) }
        return when (
            val result = registrationRepository.register(
                RegistrationData(
                    firstName = current.firstName.trim(),
                    lastName = current.lastName.trim(),
                    usernameEmail = current.identifier.trim(),
                    password = current.password,
                    alerts = current.alerts
                ),
                location
            )
        ) {
            is AppResult.Success -> {
                _state.update {
                    it.copy(
                        firstName = "",
                        lastName = "",
                        identifier = "",
                        password = "",
                        confirmation = "",
                        alerts = true,
                        isSubmitting = false,
                        isOpeningLocation = false,
                        completedIdentifier = result.data
                    )
                }
                LocationConfirmResult.Done
            }
            is AppResult.Failure -> {
                applyServerErrors(result.error)
                LocationConfirmResult.Failed(result.error)
            }
        }
    }

    fun clearCompletedRegistration() {
        _state.update { it.copy(completedIdentifier = null) }
    }

    private fun applyServerErrors(error: AppError) {
        val apiError = error as? AppError.Api
        val fieldErrors = apiError?.details.orEmpty().mapNotNull { issue ->
            val field = when (issue.field) {
                "firstName" -> RegistrationField.FirstName
                "lastName" -> RegistrationField.LastName
                "usernameEmail" -> RegistrationField.Identifier
                "password" -> RegistrationField.Password
                else -> null
            }
            field?.let { it to RegistrationFieldError.Server(issue.issue) }
        }.toMap()
        _state.update {
            it.copy(
                isSubmitting = false,
                isOpeningLocation = false,
                fieldErrors = if (apiError?.kind == ApiErrorKind.CONFLICT) {
                    fieldErrors + (
                        RegistrationField.Identifier to
                            RegistrationFieldError.Resource(R.string.register_conflict)
                        )
                } else {
                    fieldErrors
                }
            )
        }
    }

    private fun validateField(
        field: RegistrationField,
        state: RegistrationUiState
    ): Int? =
        when (field) {
            RegistrationField.FirstName ->
                RegistrationValidators.validateFirstName(state.firstName).asStringResource()
            RegistrationField.LastName ->
                RegistrationValidators.validateLastName(state.lastName).asStringResource()
            RegistrationField.Identifier ->
                RegistrationValidators.validateIdentifier(state.identifier).asStringResource()
            RegistrationField.Password ->
                RegistrationValidators.validatePassword(state.password).asStringResource()
            RegistrationField.Confirmation ->
                RegistrationValidators.validateConfirmation(
                    state.password,
                    state.confirmation
                ).asStringResource()
        }

    private fun RegistrationValidationError?.asStringResource(): Int? =
        when (this) {
            RegistrationValidationError.FirstNameRequired -> R.string.register_first_name_required
            RegistrationValidationError.LastNameRequired -> R.string.register_last_name_required
            RegistrationValidationError.NameTooLong -> R.string.register_name_too_long
            RegistrationValidationError.IdentifierInvalid -> R.string.register_identifier_invalid
            RegistrationValidationError.PasswordInvalid -> R.string.register_password_invalid
            RegistrationValidationError.PasswordMismatch -> R.string.register_password_mismatch
            null -> null
        }
}

enum class RegistrationField {
    FirstName,
    LastName,
    Identifier,
    Password,
    Confirmation
}

sealed interface RegistrationFieldError {
    data class Resource(@param:StringRes val resourceId: Int) : RegistrationFieldError
    data class Server(val message: String) : RegistrationFieldError
}

data class RegistrationUiState(
    val firstName: String = "",
    val lastName: String = "",
    val identifier: String = "",
    val password: String = "",
    val confirmation: String = "",
    val alerts: Boolean = true,
    val fieldErrors: Map<RegistrationField, RegistrationFieldError> = emptyMap(),
    val isSubmitting: Boolean = false,
    val isOpeningLocation: Boolean = false,
    val completedIdentifier: String? = null
) {
    val isFormValid: Boolean
        get() = RegistrationValidators.validateFirstName(firstName) == null &&
            RegistrationValidators.validateLastName(lastName) == null &&
            RegistrationValidators.validateIdentifier(identifier) == null &&
            RegistrationValidators.validatePassword(password) == null &&
            RegistrationValidators.validateConfirmation(password, confirmation) == null

    val canContinue: Boolean
        get() = isFormValid && !isSubmitting && !isOpeningLocation
}

sealed interface RegistrationEvent {
    data object OpenLocation : RegistrationEvent
}
