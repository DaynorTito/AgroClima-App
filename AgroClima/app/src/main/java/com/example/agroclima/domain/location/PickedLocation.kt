package com.example.agroclima.domain.location

import java.io.Serializable

data class PickedLocation(
    val latitude: Double,
    val longitude: Double,
    val city: String?,
    val country: String?
) : Serializable {
    companion object {
        const val RESULT_KEY = "picked_location"
    }
}

enum class LocationPickerMode {
    REGISTER,
    PROFILE_CHANGE,
    CROP_PICK
}

data class MapCameraTarget(
    val latitude: Double,
    val longitude: Double,
    val zoom: Double
)
