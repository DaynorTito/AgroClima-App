package com.example.agroclima.ui.common

import androidx.annotation.AttrRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.agroclima.R
import com.example.agroclima.domain.model.Health

data class HealthUi(
    @StringRes val labelResource: Int,
    @DrawableRes val iconResource: Int,
    @AttrRes val colorAttribute: Int
)

val Health.healthUi: HealthUi
    get() = when (this) {
        Health.Healthy -> HealthUi(
            R.string.health_healthy,
            R.drawable.ic_check_circle,
            R.attr.colorStatusHealthy
        )
        Health.Monitoring -> HealthUi(
            R.string.health_monitoring,
            R.drawable.ic_visibility,
            R.attr.colorStatusMonitoring
        )
        Health.Warning -> HealthUi(
            R.string.health_warning,
            R.drawable.ic_warning,
            R.attr.colorStatusWarning
        )
        Health.Emergency -> HealthUi(
            R.string.health_emergency,
            R.drawable.ic_error,
            R.attr.colorStatusEmergency
        )
    }
