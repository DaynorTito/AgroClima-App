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
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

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
        val isCoarseLocationGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val providers = selectEnabledLocationProviders(
            isFineLocationGranted,
            isCoarseLocationGranted,
            locationManager.getProviders(true)
        )
        if (providers.isEmpty()) return null

        val location = withTimeoutOrNull(LOCATION_TIMEOUT_MILLIS) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                requestCurrentLocation(providers)
            } else {
                requestSingleUpdate(providers)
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
    private suspend fun requestCurrentLocation(providers: List<String>): Location? =
        suspendCancellableCoroutine { continuation ->
            val cancellationSignals = providers.map { android.os.CancellationSignal() }
            val pendingCallbacks = AtomicInteger(providers.size)
            val completed = AtomicBoolean(false)
            continuation.invokeOnCancellation {
                cancellationSignals.forEach(android.os.CancellationSignal::cancel)
            }
            providers.forEachIndexed { index, provider ->
                locationManager.getCurrentLocation(
                    provider,
                    cancellationSignals[index],
                    appContext.mainExecutor
                ) { location ->
                    if (location != null) {
                        if (continuation.isActive && completed.compareAndSet(false, true)) {
                            continuation.resume(location)
                            cancellationSignals.forEach(android.os.CancellationSignal::cancel)
                        }
                    } else if (pendingCallbacks.decrementAndGet() == 0 &&
                        continuation.isActive &&
                        completed.compareAndSet(false, true)
                    ) {
                        continuation.resume(null)
                    }
                }
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleUpdate(providers: List<String>): Location? =
        suspendCancellableCoroutine { continuation ->
            val listeners = mutableListOf<LocationListener>()
            val completed = AtomicBoolean(false)
            fun finish(location: Location) {
                if (continuation.isActive && completed.compareAndSet(false, true)) {
                    listeners.forEach(locationManager::removeUpdates)
                    continuation.resume(location)
                }
            }

            providers.forEach { provider ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) = finish(location)

                    @Deprecated("Required by LocationListener on legacy Android versions.")
                    override fun onStatusChanged(
                        provider: String?,
                        status: Int,
                        extras: Bundle?
                    ) = Unit

                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                }
                listeners += listener
                locationManager.requestLocationUpdates(
                    provider,
                    0L,
                    0f,
                    listener,
                    Looper.getMainLooper()
                )
            }
            continuation.invokeOnCancellation {
                listeners.forEach(locationManager::removeUpdates)
            }
        }

    private companion object {
        const val LOCATION_TIMEOUT_MILLIS = 10_000L
    }
}

internal fun selectEnabledLocationProviders(
    isFineLocationGranted: Boolean,
    isCoarseLocationGranted: Boolean,
    enabledProviders: List<String>
): List<String> {
    if (!isFineLocationGranted && !isCoarseLocationGranted) return emptyList()
    val priority = if (isFineLocationGranted) {
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    } else {
        listOf(LocationManager.NETWORK_PROVIDER)
    }
    return priority.filter(enabledProviders::contains)
}
