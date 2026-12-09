package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.remote.api.UserApi
import com.example.agroclima.data.remote.dto.RegisterRequestDto
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.RegistrationData

class RegistrationRepositoryImpl(
    private val userApi: UserApi
) : RegistrationRepository {
    override suspend fun register(
        data: RegistrationData,
        location: PickedLocation
    ): AppResult<String> =
        safeApiCall(isPublicRequest = true) {
            userApi.register(
                RegisterRequestDto(
                    firstName = data.firstName.trim(),
                    lastName = data.lastName.trim(),
                    usernameEmail = data.usernameEmail.trim(),
                    password = data.password,
                    alerts = data.alerts,
                    locationLatitude = location.latitude,
                    locationLongitude = location.longitude,
                    city = location.city,
                    country = location.country
                )
            )
            data.usernameEmail.trim()
        }
}
