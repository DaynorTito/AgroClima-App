package com.example.agroclima.domain.model

enum class Health {
    Healthy,
    Monitoring,
    Warning,
    Emergency;

    companion object {
        fun fromApi(value: String?): Health =
            entries.firstOrNull {
                it.name.equals(value?.trim(), ignoreCase = true)
            } ?: Warning
    }
}
