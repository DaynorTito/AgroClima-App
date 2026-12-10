package com.example.agroclima.ui.common

import androidx.annotation.AttrRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.agroclima.R
import com.example.agroclima.domain.model.AlertSeverity

data class SeverityUi(
    @StringRes val labelResource: Int,
    @DrawableRes val iconResource: Int,
    @AttrRes val colorAttribute: Int
)

val AlertSeverity.severityUi: SeverityUi
    get() = when (this) {
        AlertSeverity.Low -> SeverityUi(
            R.string.severity_low,
            R.drawable.ic_info,
            R.attr.colorStatusMonitoring
        )
        AlertSeverity.Medium -> SeverityUi(
            R.string.severity_medium,
            R.drawable.ic_warning,
            R.attr.colorStatusWarning
        )
        AlertSeverity.High -> SeverityUi(
            R.string.severity_high,
            R.drawable.ic_warning,
            R.attr.colorStatusWarning
        )
        AlertSeverity.Critical -> SeverityUi(
            R.string.severity_critical,
            R.drawable.ic_error,
            R.attr.colorStatusEmergency
        )
        AlertSeverity.Warning -> SeverityUi(
            R.string.severity_warning,
            R.drawable.ic_warning,
            R.attr.colorStatusWarning
        )
    }
