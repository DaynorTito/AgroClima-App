@file:Suppress("DEPRECATION")

package com.example.agroclima.ui.map

import android.content.Context
import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import com.example.agroclima.domain.location.MapCameraTarget
import com.example.agroclima.domain.location.PickedLocation
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView

class AgroMapView(
    context: Context,
    private val container: FrameLayout
) {
    private val mapView: MapView
    private var map: MapLibreMap? = null
    private var marker: Marker? = null
    private var selectedLocation: PickedLocation? = null
    private var currentCamera: MapCameraTarget? = null
    private var isStyleLoaded = false
    private var mapTapListener: ((Double, Double) -> Unit)? = null
    private var cameraListener: ((MapCameraTarget) -> Unit)? = null

    init {
        MapLibre.getInstance(context.applicationContext)
        mapView = MapView(context)
        container.addView(
            mapView,
            0,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    fun initialize(
        initialCamera: MapCameraTarget,
        initialLocation: PickedLocation?,
        interactive: Boolean,
        onMapTap: (Double, Double) -> Unit,
        onCameraChanged: (MapCameraTarget) -> Unit,
        onPreviewTap: (() -> Unit)? = null
    ) {
        selectedLocation = initialLocation
        currentCamera = initialCamera
        mapTapListener = onMapTap
        cameraListener = onCameraChanged
        mapView.getMapAsync { mapLibreMap ->
            map = mapLibreMap
            mapLibreMap.uiSettings.apply {
                isScrollGesturesEnabled = interactive
                isZoomGesturesEnabled = interactive
                isRotateGesturesEnabled = interactive
                isTiltGesturesEnabled = interactive
                isDoubleTapGesturesEnabled = interactive
                isQuickZoomGesturesEnabled = interactive
            }
            mapLibreMap.setStyle(MapStyleProvider.LIBERTY_STYLE_URL) {
                setCamera(currentCamera ?: initialCamera, animate = false)
                updateMarker(selectedLocation)
                isStyleLoaded = true
            }
            mapLibreMap.addOnMapClickListener { point ->
                if (interactive) {
                    mapTapListener?.invoke(point.latitude, point.longitude)
                    true
                } else {
                    onPreviewTap?.invoke()
                    onPreviewTap != null
                }
            }
            mapLibreMap.addOnCameraIdleListener {
                val cameraPosition = mapLibreMap.cameraPosition
                val target = cameraPosition.target ?: return@addOnCameraIdleListener
                val camera = MapCameraTarget(
                    target.latitude,
                    target.longitude,
                    cameraPosition.zoom.toDouble()
                )
                if (isStyleLoaded) {
                    currentCamera = camera
                    cameraListener?.invoke(camera)
                }
            }
        }
    }

    fun updateSelection(location: PickedLocation?) {
        if (selectedLocation == location) return
        selectedLocation = location
        updateMarker(location)
    }

    fun moveCamera(camera: MapCameraTarget, animate: Boolean = true) {
        currentCamera = camera
        setCamera(camera, animate)
    }

    fun zoomIn() {
        map?.animateCamera(CameraUpdateFactory.zoomIn())
    }

    fun zoomOut() {
        map?.animateCamera(CameraUpdateFactory.zoomOut())
    }

    fun onCreate(savedInstanceState: Bundle?) = mapView.onCreate(savedInstanceState)
    fun onStart() = mapView.onStart()
    fun onResume() = mapView.onResume()
    fun onPause() = mapView.onPause()
    fun onStop() = mapView.onStop()
    fun onDestroy() = mapView.onDestroy()
    fun onLowMemory() = mapView.onLowMemory()
    fun onSaveInstanceState(outState: Bundle) = mapView.onSaveInstanceState(outState)

    private fun setCamera(camera: MapCameraTarget, animate: Boolean) {
        val update = CameraUpdateFactory.newLatLngZoom(
            LatLng(camera.latitude, camera.longitude),
            camera.zoom
        )
        if (animate) {
            map?.animateCamera(update)
        } else {
            map?.moveCamera(update)
        }
    }

    private fun updateMarker(location: PickedLocation?) {
        val mapLibreMap = map ?: return
        marker?.let(mapLibreMap::removeMarker)
        marker = location?.let {
            mapLibreMap.addMarker(
                MarkerOptions().position(LatLng(it.latitude, it.longitude))
            )
        }
    }
}
