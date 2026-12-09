package com.example.agroclima.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.UserRepository
import com.example.agroclima.domain.model.FieldUpdate
import com.example.agroclima.domain.model.ProfileUpdate
import com.example.agroclima.domain.model.UserProfile
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EditProfileViewModel(
    private val userRepository: UserRepository
) : ViewModel() {
    private val _state = MutableStateFlow(EditProfileUiState())
    val state = _state.asStateFlow()
    private val eventChannel = Channel<EditProfileEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()
    private var initialized = false

    init {
        viewModelScope.launch {
            userRepository.observeProfile().collect { profile ->
                _state.update { current ->
                    if (profile == null) current
                    else if (!initialized) {
                        initialized = true
                        current.copy(
                            profile = profile,
                            firstName = profile.firstName,
                            lastName = profile.lastName,
                            city = profile.city.orEmpty(),
                            country = profile.country.orEmpty()
                        )
                    } else {
                        current.copy(profile = profile)
                    }
                }
            }
        }
    }

    fun onFirstNameChanged(value: String) = updateForm { copy(firstName = value, firstNameError = null) }
    fun onLastNameChanged(value: String) = updateForm { copy(lastName = value, lastNameError = null) }
    fun onCityChanged(value: String) = updateForm { copy(city = value, cityError = null) }
    fun onCountryChanged(value: String) = updateForm { copy(country = value, countryError = null) }
    fun onFirstNameFocusLost() = _state.update { it.copy(firstNameError = it.validateName(it.firstName)) }
    fun onLastNameFocusLost() = _state.update { it.copy(lastNameError = it.validateName(it.lastName)) }
    fun onCityFocusLost() = _state.update { it.copy(cityError = it.validateOptional(it.city)) }
    fun onCountryFocusLost() = _state.update { it.copy(countryError = it.validateOptional(it.country)) }

    fun save() {
        val current = _state.value
        val profile = current.profile ?: return
        val validated = current.validate()
        _state.value = validated
        if (!validated.canSave) return

        val update = ProfileUpdate(
            firstName = current.firstName.trim().takeIf { it != profile.firstName },
            lastName = current.lastName.trim().takeIf { it != profile.lastName },
            city = current.city.toFieldUpdate(profile.city),
            country = current.country.toFieldUpdate(profile.country)
        )
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            when (val result = userRepository.updateProfile(update)) {
                is AppResult.Success -> {
                    _state.update {
                        it.copy(
                            profile = result.data,
                            firstName = result.data.firstName,
                            lastName = result.data.lastName,
                            city = result.data.city.orEmpty(),
                            country = result.data.country.orEmpty(),
                            isSaving = false
                        )
                    }
                    eventChannel.send(EditProfileEvent.Updated)
                }
                is AppResult.Failure -> {
                    _state.update { it.copy(isSaving = false) }
                    when (val error = result.error) {
                        is AppError.Api -> if (error.kind == ApiErrorKind.VALIDATION) {
                            val fields = error.details.map { it.field }.toSet()
                            _state.update {
                                it.copy(
                                    firstNameError = if ("firstName" in fields) ProfileFieldError.INVALID else it.firstNameError,
                                    lastNameError = if ("lastName" in fields) ProfileFieldError.INVALID else it.lastNameError,
                                    cityError = if ("city" in fields) ProfileFieldError.INVALID else it.cityError,
                                    countryError = if ("country" in fields) ProfileFieldError.INVALID else it.countryError
                                )
                            }
                            if (fields.none { it in PROFILE_FIELDS }) {
                                eventChannel.send(EditProfileEvent.Failed)
                            }
                        } else {
                            eventChannel.send(EditProfileEvent.Failed)
                        }
                        else -> eventChannel.send(EditProfileEvent.Failed)
                    }
                }
            }
        }
    }

    private inline fun updateForm(crossinline transform: EditProfileUiState.() -> EditProfileUiState) {
        _state.update { it.transform() }
    }

    private fun String.toFieldUpdate(current: String?): FieldUpdate<String> {
        val normalized = trim()
        return when {
            normalized == current.orEmpty() -> FieldUpdate.Unchanged
            normalized.isEmpty() -> FieldUpdate.Clear
            else -> FieldUpdate.Set(normalized)
        }
    }

    private companion object {
        val PROFILE_FIELDS = setOf("firstName", "lastName", "city", "country")
    }
}

data class EditProfileUiState(
    val profile: UserProfile? = null,
    val firstName: String = "",
    val lastName: String = "",
    val city: String = "",
    val country: String = "",
    val firstNameError: ProfileFieldError? = null,
    val lastNameError: ProfileFieldError? = null,
    val cityError: ProfileFieldError? = null,
    val countryError: ProfileFieldError? = null,
    val isSaving: Boolean = false
) {
    val hasChanged: Boolean
        get() = profile?.let {
            firstName.trim() != it.firstName ||
                lastName.trim() != it.lastName ||
                city.trim() != it.city.orEmpty() ||
                country.trim() != it.country.orEmpty()
        } == true

    val canSave: Boolean
        get() = profile != null && hasChanged && !isSaving &&
            validate().let {
                it.firstNameError == null &&
                    it.lastNameError == null &&
                    it.cityError == null &&
                    it.countryError == null
            }

    fun validate(): EditProfileUiState = copy(
        firstNameError = validateName(firstName),
        lastNameError = validateName(lastName),
        cityError = validateOptional(city),
        countryError = validateOptional(country)
    )

    internal fun validateName(value: String): ProfileFieldError? = when {
        value.trim().isEmpty() -> ProfileFieldError.REQUIRED
        value.trim().length > MAX_NAME_LENGTH -> ProfileFieldError.TOO_LONG
        else -> null
    }

    internal fun validateOptional(value: String): ProfileFieldError? =
        if (value.trim().length > MAX_PLACE_LENGTH) ProfileFieldError.TOO_LONG else null

    private companion object {
        const val MAX_NAME_LENGTH = 50
        const val MAX_PLACE_LENGTH = 100
    }
}

enum class ProfileFieldError {
    REQUIRED,
    TOO_LONG,
    INVALID
}

sealed interface EditProfileEvent {
    data object Updated : EditProfileEvent
    data object Failed : EditProfileEvent
}
