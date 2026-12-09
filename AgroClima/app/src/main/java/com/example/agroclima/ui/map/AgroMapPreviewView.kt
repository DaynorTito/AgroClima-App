package com.example.agroclima.ui.map

import android.content.Context
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.findViewTreeLifecycleOwner
import com.example.agroclima.databinding.ViewAgroMapPreviewBinding
import com.example.agroclima.domain.location.CameraDefaults
import com.example.agroclima.domain.location.PickedLocation

class AgroMapPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), DefaultLifecycleObserver {
    private val binding = ViewAgroMapPreviewBinding.inflate(
        LayoutInflater.from(context),
        this,
        true
    )
    private val map = AgroMapView(context, binding.mapContainer)
    private var isEditable = false
    private var onEditLocation: (() -> Unit)? = null
    private var lifecycleOwner: LifecycleOwner? = null
    private var memoryCallbackRegistered = false
    private val memoryCallbacks = object : ComponentCallbacks2 {
        override fun onConfigurationChanged(newConfig: Configuration) = Unit
        override fun onLowMemory() = map.onLowMemory()
        override fun onTrimMemory(level: Int) = Unit
    }

    init {
        map.onCreate(null)
        map.initialize(
            initialCamera = CameraDefaults.forLocation(null),
            initialLocation = null,
            interactive = false,
            onMapTap = { _, _ -> },
            onCameraChanged = {},
            onPreviewTap = { if (isEditable) onEditLocation?.invoke() }
        )
    }

    fun render(
        location: PickedLocation?,
        editable: Boolean = false,
        onEditLocation: (() -> Unit)? = null
    ) {
        require(!editable || onEditLocation != null) {
            "Editable map previews require a location action."
        }
        isEditable = editable
        this.onEditLocation = onEditLocation
        map.updateSelection(location)
        map.moveCamera(CameraDefaults.forLocation(location), animate = false)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val owner = requireNotNull(findViewTreeLifecycleOwner()) {
            "Map previews must be attached to a lifecycle owner."
        }
        if (!memoryCallbackRegistered) {
            context.applicationContext.registerComponentCallbacks(memoryCallbacks)
            memoryCallbackRegistered = true
        }
        lifecycleOwner = owner.also {
            it.lifecycle.addObserver(this)
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        map.onStart()
    }

    override fun onResume(owner: LifecycleOwner) {
        map.onResume()
    }

    override fun onPause(owner: LifecycleOwner) {
        map.onPause()
    }

    override fun onStop(owner: LifecycleOwner) {
        map.onStop()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        map.onDestroy()
        owner.lifecycle.removeObserver(this)
        lifecycleOwner = null
        if (memoryCallbackRegistered) {
            context.applicationContext.unregisterComponentCallbacks(memoryCallbacks)
            memoryCallbackRegistered = false
        }
    }
}
