package com.example.agroclima.data.location

import com.example.agroclima.domain.location.PickedLocation

fun interface DeviceLocationProvider {
    suspend fun currentLocation(): PickedLocation?
}
