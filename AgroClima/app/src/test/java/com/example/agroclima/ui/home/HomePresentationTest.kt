package com.example.agroclima.ui.home

import com.example.agroclima.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Test

class HomePresentationTest {
    @Test
    fun locationUsesAvailablePlaceNamesAndFallsBackToCoordinates() {
        assertEquals(
            HomeLocationLine.Place("Cochabamba, Bolivia"),
            HomePresentation.locationLine(profile(city = " Cochabamba ", country = "Bolivia"))
        )
        assertEquals(
            HomeLocationLine.Place("Bolivia"),
            HomePresentation.locationLine(profile(city = null, country = "Bolivia"))
        )
        assertEquals(
            HomeLocationLine.Place("Cochabamba"),
            HomePresentation.locationLine(profile(city = "Cochabamba", country = " "))
        )
        assertEquals(
            HomeLocationLine.Coordinates(-17.39, -66.16),
            HomePresentation.locationLine(profile(city = null, country = null))
        )
    }

    private fun profile(city: String?, country: String?) = UserProfile(
        id = "user-id",
        firstName = "Ana",
        lastName = "Farmer",
        usernameEmail = "ana@example.com",
        alerts = true,
        locationLatitude = -17.39,
        locationLongitude = -66.16,
        city = city,
        country = country,
        createdAt = "2026-01-01T00:00:00Z"
    )
}
