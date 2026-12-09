package com.example.agroclima.ui.profile

import com.example.agroclima.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileFormValidationTest {
    private val profile = UserProfile(
        id = "user-1",
        firstName = "Ana",
        lastName = "Farmer",
        usernameEmail = "ana@example.com",
        alerts = true,
        locationLatitude = -17.39,
        locationLongitude = -66.16,
        city = "Cochabamba",
        country = "Bolivia",
        createdAt = "2026-01-01T00:00:00Z"
    )

    @Test
    fun editProfileAcceptsNameAndPlaceBoundariesAndRequiresChanges() {
        val valid = EditProfileUiState(
            profile = profile,
            firstName = "A".repeat(50),
            lastName = "Farmer",
            city = "C".repeat(100),
            country = "Bolivia"
        )
        assertEquals(null, valid.validate().firstNameError)
        assertEquals(null, valid.validate().cityError)
        assertTrue(valid.canSave)

        val tooLong = valid.copy(
            firstName = "A".repeat(51),
            city = "C".repeat(101),
            country = "B".repeat(101)
        )
        assertEquals(ProfileFieldError.TOO_LONG, tooLong.validate().firstNameError)
        assertEquals(ProfileFieldError.TOO_LONG, tooLong.validate().cityError)
        assertEquals(ProfileFieldError.TOO_LONG, tooLong.validate().countryError)
        assertFalse(tooLong.canSave)

        assertFalse(
            EditProfileUiState(
                profile = profile,
                firstName = profile.firstName,
                lastName = profile.lastName,
                city = profile.city.orEmpty(),
                country = profile.country.orEmpty()
            ).canSave
        )
    }

    @Test
    fun passwordFormRequiresRulesAndMatchingConfirmation() {
        val valid = ChangePasswordUiState(
            currentPassword = "OldPass1!",
            newPassword = "NewPass2!",
            confirmation = "NewPass2!"
        )
        assertTrue(valid.canSubmit)
        assertFalse(valid.copy(newPassword = "weak").canSubmit)
        assertFalse(valid.copy(confirmation = "NewPass3!").canSubmit)
    }
}
