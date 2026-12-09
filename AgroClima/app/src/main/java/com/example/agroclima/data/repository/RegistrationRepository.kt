package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.RegistrationData

interface RegistrationRepository {
    suspend fun register(
        data: RegistrationData,
        location: PickedLocation
    ): AppResult<String>
}
