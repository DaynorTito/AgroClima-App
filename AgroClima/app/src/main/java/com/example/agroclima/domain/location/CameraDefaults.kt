package com.example.agroclima.domain.location

object CameraDefaults {
    fun forLocation(location: PickedLocation?): MapCameraTarget =
        if (location == null) {
            MapCameraTarget(BOLIVIA_LATITUDE, BOLIVIA_LONGITUDE, DEFAULT_ZOOM)
        } else {
            MapCameraTarget(location.latitude, location.longitude, LOCATION_ZOOM)
        }

    private const val BOLIVIA_LATITUDE = -16.5
    private const val BOLIVIA_LONGITUDE = -64.5
    private const val DEFAULT_ZOOM = 5.0
    private const val LOCATION_ZOOM = 15.0
}
