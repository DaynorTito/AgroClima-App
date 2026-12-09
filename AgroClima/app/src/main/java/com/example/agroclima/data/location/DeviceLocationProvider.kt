package com.example.agroclima.data.location

import android.location.Location

fun interface DeviceLocationProvider {
    suspend fun currentLocation(): Location?
}
