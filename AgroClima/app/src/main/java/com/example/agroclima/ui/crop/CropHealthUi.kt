package com.example.agroclima.ui.crop

import com.example.agroclima.R
import com.example.agroclima.domain.model.Health

internal val Health.labelResource: Int
    get() = when (this) {
        Health.Healthy -> R.string.health_healthy
        Health.Monitoring -> R.string.health_monitoring
        Health.Warning -> R.string.health_warning
        Health.Emergency -> R.string.health_emergency
    }

internal val Health.iconResource: Int
    get() = when (this) {
        Health.Healthy -> R.drawable.ic_health_healthy
        Health.Monitoring -> R.drawable.ic_health_monitoring
        Health.Warning -> R.drawable.ic_health_warning
        Health.Emergency -> R.drawable.ic_health_emergency
    }

internal val Health.tintResource: Int
    get() = when (this) {
        Health.Healthy -> R.color.status_healthy
        Health.Monitoring -> R.color.status_monitoring
        Health.Warning -> R.color.status_warning
        Health.Emergency -> R.color.status_emergency
    }
