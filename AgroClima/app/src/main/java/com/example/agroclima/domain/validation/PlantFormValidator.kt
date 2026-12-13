package com.example.agroclima.domain.validation

object PlantFormValidator {
    fun validateName(name: String): String? = when {
        name.trim().isEmpty() -> "required"
        name.trim().length > MAX_NAME_LENGTH -> "too_long"
        else -> null
    }

    fun validateType(type: String): String? = when {
        type.trim().isEmpty() -> "required"
        type.trim().length > MAX_TYPE_LENGTH -> "too_long"
        else -> null
    }

    fun validateAge(age: String, isEditing: Boolean, originalAge: Int?): String? {
        if (age.isBlank()) {
            return if (isEditing && originalAge != null) "age_required" else null
        }
        val parsed = age.toIntOrNull() ?: return "age_invalid"
        if (parsed < 0) return "age_invalid"
        return null
    }

    fun validateDescription(description: String): String? =
        if (description.length > MAX_DESCRIPTION_LENGTH) "too_long" else null

    private const val MAX_NAME_LENGTH = 100
    private const val MAX_TYPE_LENGTH = 50
    private const val MAX_DESCRIPTION_LENGTH = 500
}
