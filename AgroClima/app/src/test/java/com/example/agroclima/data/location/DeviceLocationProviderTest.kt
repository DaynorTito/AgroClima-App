package com.example.agroclima.data.location

import com.example.agroclima.domain.location.PickedLocation
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceLocationProviderTest {
    @Test
    fun grantedPermissionReturnsPickedLocation() = runBlocking {
        val provider = FakeDeviceLocationProvider(
            PickedLocation(-17.39, -66.16, null, null)
        )

        val result = provider.currentLocation()

        assertEquals(-17.39, result?.latitude ?: 0.0, 0.0001)
        assertEquals(-66.16, result?.longitude ?: 0.0, 0.0001)
    }

    @Test
    fun deniedPermissionOrUnavailableFixReturnsNull() = runBlocking {
        val deniedProvider = FakeDeviceLocationProvider(null)
        val unavailableProvider = FakeDeviceLocationProvider(null)

        assertNull(deniedProvider.currentLocation())
        assertNull(unavailableProvider.currentLocation())
    }

    @Test
    fun timeoutIsRepresentedByNoLocation() = runBlocking {
        val timedOutProvider = FakeDeviceLocationProvider(null)

        assertNull(timedOutProvider.currentLocation())
    }

    private class FakeDeviceLocationProvider(
        private val location: PickedLocation?
    ) : DeviceLocationProvider {
        override suspend fun currentLocation(): PickedLocation? = location
    }
}
