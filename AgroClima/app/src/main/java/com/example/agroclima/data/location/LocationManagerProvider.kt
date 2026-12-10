package com.example.agroclima.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.agroclima.domain.location.PickedLocation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class LocationManagerProvider(
    context: Context,
    private val locationManager: LocationManager =
        requireNotNull(context.applicationContext.getSystemService(LocationManager::class.java)) {
            "Location service is unavailable."
        },
    private val appContext: Context = context.applicationContext
) : DeviceLocationProvider {
    @SuppressLint("MissingPermission")
    override suspend fun currentLocation(): PickedLocation? {
        val isFineLocationGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val provider = if (isFineLocationGranted) {
            locationManager.getProviders(true)
                .firstOrNull { it == LocationManager.GPS_PROVIDER }
                ?: locationManager.getProviders(true)
                    .firstOrNull { it == LocationManager.NETWORK_PROVIDER }
        } else {
            locationManager.getProviders(true)
                .firstOrNull { it == LocationManager.NETWORK_PROVIDER }
        } ?: return null

        val location = withTimeoutOrNull(LOCATION_TIMEOUT_MILLIS) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                requestCurrentLocation(provider)
            } else {
                requestSingleUpdate(provider)
            }
        }
        return location?.let {
            PickedLocation(
                latitude = it.latitude,
                longitude = it.longitude,
                city = null,
                country = null
            )
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocation(provider: String): Location? =
        suspendCancellableCoroutine { continuation ->
            val cancellationSignal = android.os.CancellationSignal()
            continuation.invokeOnCancellation { cancellationSignal.cancel() }
            locationManager.getCurrentLocation(
                provider,
                cancellationSignal,
                appContext.mainExecutor
            ) { location ->
                if (continuation.isActive) continuation.resume(location)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleUpdate(provider: String): Location? =
        suspendCancellableCoroutine { continuation ->
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    locationManager.removeUpdates(this)
                    if (continuation.isActive) continuation.resume(location)
                }

                @Deprecated("Required by LocationListener on legacy Android versions.")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
            }
            continuation.invokeOnCancellation {
                locationManager.removeUpdates(listener)
            }
            locationManager.requestLocationUpdates(
                provider,
                0L,
                0f,
                listener,
                Looper.getMainLooper()
            )
        }

    private companion object {
        const val LOCATION_TIMEOUT_MILLIS = 10_000L
    }
}
