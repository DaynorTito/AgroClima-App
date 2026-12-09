package com.example.agroclima.domain.model

enum class AlertSeverity {
    Low,
    Medium,
    High,
    Critical,
    Warning;

    companion object {
        fun fromApi(value: String?): AlertSeverity =
            when (value?.trim()?.lowercase()) {
                "low" -> Low
                "medium" -> Medium
                "high" -> High
                "so_high" -> Critical
                "warning" -> Warning
                else -> Warning
            }
    }
}
