package com.example.agroclima.domain.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationRulesTest {
    @Test
    fun cameraDefaultsUseBoliviaOrSelectedPoint() {
        assertEquals(MapCameraTarget(-16.5, -64.5, 5.0), CameraDefaults.forLocation(null))
        assertEquals(
            MapCameraTarget(-17.39, -66.16, 15.0),
            CameraDefaults.forLocation(PickedLocation(-17.39, -66.16, null, null))
        )
    }

    @Test
    fun coordinateValidatorIncludesBoundariesAndRejectsInvalidValues() {
        assertTrue(LocationValidator.isValid(-90.0, -180.0))
        assertTrue(LocationValidator.isValid(90.0, 180.0))
        assertFalse(LocationValidator.isValid(90.01, 0.0))
        assertFalse(LocationValidator.isValid(0.0, -180.01))
        assertFalse(LocationValidator.isValid(Double.NaN, 0.0))
        assertFalse(LocationValidator.isValid(0.0, Double.POSITIVE_INFINITY))
    }
}
