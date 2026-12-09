package com.example.agroclima.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RegistrationValidatorsTest {
    @Test
    fun namesRequireContentAndAllowFiftyCharacters() {
        assertEquals(
            RegistrationValidationError.FirstNameRequired,
            RegistrationValidators.validateFirstName("  ")
        )
        assertNull(RegistrationValidators.validateFirstName("A".repeat(50)))
        assertEquals(
            RegistrationValidationError.NameTooLong,
            RegistrationValidators.validateLastName("A".repeat(51))
        )
    }

    @Test
    fun identifierAcceptsEmailOrAlphanumericUsername() {
        assertNull(RegistrationValidators.validateIdentifier("farmer@example.com"))
        assertNull(RegistrationValidators.validateIdentifier("farmer01"))
        assertEquals(
            RegistrationValidationError.IdentifierInvalid,
            RegistrationValidators.validateIdentifier("ab")
        )
        assertEquals(
            RegistrationValidationError.IdentifierInvalid,
            RegistrationValidators.validateIdentifier("farmer_01")
        )
        assertEquals(
            RegistrationValidationError.IdentifierInvalid,
            RegistrationValidators.validateIdentifier("a".repeat(256))
        )
    }

    @Test
    fun passwordRequiresLengthAndAllCharacterCategories() {
        assertNull(RegistrationValidators.validatePassword("Abcdef1!"))
        assertNull(RegistrationValidators.validatePassword("Abcdef1!" + "a".repeat(120)))

        listOf(
            "Abc1!",
            "abcdef1!",
            "ABCDEFG1!",
            "Abcdefg!",
            "Abcdef12",
            "Abcdef1!" + "a".repeat(121)
        ).forEach { password ->
            assertEquals(
                RegistrationValidationError.PasswordInvalid,
                RegistrationValidators.validatePassword(password)
            )
        }
    }

    @Test
    fun confirmationMustMatchPasswordExactly() {
        assertNull(RegistrationValidators.validateConfirmation("Abcdef1!", "Abcdef1!"))
        assertEquals(
            RegistrationValidationError.PasswordMismatch,
            RegistrationValidators.validateConfirmation("Abcdef1!", "abcdef1!")
        )
    }
}
