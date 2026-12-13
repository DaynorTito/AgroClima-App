package com.example.agroclima.ui.home

import android.content.Context
import com.example.agroclima.R
import com.example.agroclima.domain.model.UserProfile

object HomePresentation {
    internal fun locationLine(profile: UserProfile): HomeLocationLine {
        val place = listOfNotNull(
            profile.city?.trim()?.takeIf(String::isNotEmpty),
            profile.country?.trim()?.takeIf(String::isNotEmpty)
        ).joinToString(", ")
        return if (place.isNotBlank()) {
            HomeLocationLine.Place(place)
        } else {
            HomeLocationLine.Coordinates(
                profile.locationLatitude,
                profile.locationLongitude
            )
        }
    }

    fun locationText(context: Context, profile: UserProfile): String =
        when (val line = locationLine(profile)) {
            is HomeLocationLine.Place -> line.value
            is HomeLocationLine.Coordinates -> context.getString(
                R.string.home_location_coordinates,
                line.latitude,
                line.longitude
            )
        }
}

internal sealed interface HomeLocationLine {
    data class Place(val value: String) : HomeLocationLine
    data class Coordinates(val latitude: Double, val longitude: Double) : HomeLocationLine
}
