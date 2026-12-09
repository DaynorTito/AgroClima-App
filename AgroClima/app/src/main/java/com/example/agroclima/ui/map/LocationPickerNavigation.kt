package com.example.agroclima.ui.map

import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.agroclima.NavGraphDirections
import com.example.agroclima.domain.location.LocationPickerMode
import com.example.agroclima.domain.location.PickedLocation

fun Fragment.openCropLocationPicker(location: PickedLocation?) {
    findNavController().navigate(
        NavGraphDirections.actionGlobalLocationPicker(
            mode = LocationPickerMode.CROP_PICK.name,
            initialLatitude = location?.latitude?.toString(),
            initialLongitude = location?.longitude?.toString()
        )
    )
}
