package com.example.agroclima.domain.validation

import com.example.agroclima.domain.location.LocationValidator
import com.example.agroclima.domain.location.PickedLocation

object CropFormValidator {
    fun validateName(name: String): CropFormValidationError? = when {
        name.trim().isEmpty() -> CropFormValidationError.NameRequired
        name.trim().length > MAX_NAME_LENGTH -> CropFormValidationError.NameTooLong
        else -> null
    }

    fun validateDescription(description: String): CropFormValidationError? =
        if (description.length > MAX_DESCRIPTION_LENGTH) {
            CropFormValidationError.DescriptionTooLong
        } else {
            null
        }

    fun validateLocation(location: PickedLocation?): CropFormValidationError? = when {
        location == null -> CropFormValidationError.LocationRequired
        !LocationValidator.isValid(location.latitude, location.longitude) ->
            CropFormValidationError.LocationInvalid
        else -> null
    }

    const val MAX_NAME_LENGTH = 100
    const val MAX_DESCRIPTION_LENGTH = 500
}

enum class CropFormValidationError {
    NameRequired,
    NameTooLong,
    DescriptionTooLong,
    LocationRequired,
    LocationInvalid
}
