package com.example.agroclima.domain.validation

object RegistrationValidators {
    private val usernamePattern = Regex("^[A-Za-z0-9]{3,30}$")
    private val emailPattern = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateFirstName(value: String): RegistrationValidationError? =
        validateName(value, RegistrationValidationError.FirstNameRequired)

    fun validateLastName(value: String): RegistrationValidationError? =
        validateName(value, RegistrationValidationError.LastNameRequired)

    fun validateIdentifier(value: String): RegistrationValidationError? {
        val identifier = value.trim()
        if (identifier.isEmpty()) return RegistrationValidationError.IdentifierInvalid
        if (identifier.length > MAX_IDENTIFIER_LENGTH) {
            return RegistrationValidationError.IdentifierInvalid
        }
        return if (usernamePattern.matches(identifier) || emailPattern.matches(identifier)) {
            null
        } else {
            RegistrationValidationError.IdentifierInvalid
        }
    }

    fun validatePassword(value: String): RegistrationValidationError? =
        if (
            value.length in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH &&
            value.any(Char::isUpperCase) &&
            value.any(Char::isLowerCase) &&
            value.any(Char::isDigit) &&
            value.any { !it.isLetterOrDigit() && !it.isWhitespace() }
        ) {
            null
        } else {
            RegistrationValidationError.PasswordInvalid
        }

    fun validateConfirmation(password: String, confirmation: String): RegistrationValidationError? =
        if (password == confirmation) null else RegistrationValidationError.PasswordMismatch

    private fun validateName(
        value: String,
        requiredError: RegistrationValidationError
    ): RegistrationValidationError? = when {
        value.trim().isEmpty() -> requiredError
        value.trim().length > MAX_NAME_LENGTH -> RegistrationValidationError.NameTooLong
        else -> null
    }

    private const val MAX_NAME_LENGTH = 50
    private const val MAX_IDENTIFIER_LENGTH = 255
    private const val MIN_PASSWORD_LENGTH = 8
    private const val MAX_PASSWORD_LENGTH = 128
}

enum class RegistrationValidationError {
    FirstNameRequired,
    LastNameRequired,
    NameTooLong,
    IdentifierInvalid,
    PasswordInvalid,
    PasswordMismatch
}
