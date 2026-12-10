package com.example.agroclima.domain.model

import com.example.agroclima.R
import com.example.agroclima.ui.common.healthUi
import com.example.agroclima.ui.common.severityUi
import org.junit.Assert.assertEquals
import org.junit.Test

class SemanticStatusTest {
    @Test
    fun healthFromApiMapsEveryValueAndUnknownToWarning() {
        assertEquals(Health.Healthy, Health.fromApi("Healthy"))
        assertEquals(Health.Monitoring, Health.fromApi("Monitoring"))
        assertEquals(Health.Warning, Health.fromApi("Warning"))
        assertEquals(Health.Emergency, Health.fromApi("Emergency"))
        assertEquals(Health.Warning, Health.fromApi("unknown"))
        assertEquals(Health.Warning, Health.fromApi(null))
    }

    @Test
    fun healthUiMapsLabelIconAndColorAttribute() {
        assertEquals(R.string.health_healthy, Health.Healthy.healthUi.labelResource)
        assertEquals(R.drawable.ic_check_circle, Health.Healthy.healthUi.iconResource)
        assertEquals(R.attr.colorStatusHealthy, Health.Healthy.healthUi.colorAttribute)
        assertEquals(R.attr.colorStatusEmergency, Health.Emergency.healthUi.colorAttribute)
    }

    @Test
    fun alertSeverityFromApiMapsEveryValueAndUnknownToWarning() {
        assertEquals(AlertSeverity.Low, AlertSeverity.fromApi("low"))
        assertEquals(AlertSeverity.Medium, AlertSeverity.fromApi("medium"))
        assertEquals(AlertSeverity.High, AlertSeverity.fromApi("high"))
        assertEquals(AlertSeverity.Critical, AlertSeverity.fromApi("so_high"))
        assertEquals(AlertSeverity.Warning, AlertSeverity.fromApi("warning"))
        assertEquals(AlertSeverity.Warning, AlertSeverity.fromApi("unknown"))
        assertEquals(AlertSeverity.Warning, AlertSeverity.fromApi(""))
    }

    @Test
    fun severityUiMapsLabelIconAndColorAttribute() {
        assertEquals(R.string.severity_low, AlertSeverity.Low.severityUi.labelResource)
        assertEquals(R.drawable.ic_info, AlertSeverity.Low.severityUi.iconResource)
        assertEquals(R.attr.colorStatusMonitoring, AlertSeverity.Low.severityUi.colorAttribute)
        assertEquals(R.attr.colorStatusEmergency, AlertSeverity.Critical.severityUi.colorAttribute)
    }
}
