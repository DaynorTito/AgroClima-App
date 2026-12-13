package com.example.agroclima.data.location

import android.location.LocationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationProviderSelectionTest {
    @Test
    fun finePermissionUsesGpsAndNetworkAsConcurrentFallbacks() {
        assertEquals(
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER),
            selectEnabledLocationProviders(
                isFineLocationGranted = true,
                isCoarseLocationGranted = true,
                enabledProviders = listOf(
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.GPS_PROVIDER
                )
            )
        )
    }

    @Test
    fun coarsePermissionUsesOnlyTheNetworkProvider() {
        assertEquals(
            listOf(LocationManager.NETWORK_PROVIDER),
            selectEnabledLocationProviders(
                isFineLocationGranted = false,
                isCoarseLocationGranted = true,
                enabledProviders = listOf(
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER
                )
            )
        )
    }

    @Test
    fun noPermissionOrEnabledProviderReturnsNoCandidates() {
        assertTrue(
            selectEnabledLocationProviders(
                isFineLocationGranted = false,
                isCoarseLocationGranted = false,
                enabledProviders = listOf(LocationManager.GPS_PROVIDER)
            ).isEmpty()
        )
        assertTrue(
            selectEnabledLocationProviders(
                isFineLocationGranted = true,
                isCoarseLocationGranted = false,
                enabledProviders = emptyList()
            ).isEmpty()
        )
    }
}
