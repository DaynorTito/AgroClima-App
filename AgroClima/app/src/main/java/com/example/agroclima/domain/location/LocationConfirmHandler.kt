package com.example.agroclima.domain.location

import com.example.agroclima.core.result.AppError

fun interface LocationConfirmHandler {
    suspend fun confirm(location: PickedLocation): LocationConfirmResult
}

sealed interface LocationConfirmResult {
    data object Done : LocationConfirmResult
    data class Failed(val error: AppError) : LocationConfirmResult
}
