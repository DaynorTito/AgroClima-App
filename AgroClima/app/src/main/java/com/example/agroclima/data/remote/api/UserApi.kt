package com.example.agroclima.data.remote.api

import com.example.agroclima.data.remote.dto.ProfileEnvelopeDto
import com.example.agroclima.data.remote.dto.RegisterRequestDto
import com.example.agroclima.data.remote.dto.RegisterResponseDto
import com.example.agroclima.data.remote.dto.AlertPreferencesEnvelopeDto
import com.example.agroclima.data.remote.dto.UpdateLocationRequestDto
import com.example.agroclima.data.remote.dto.UpdateLocationResponseDto
import com.example.agroclima.data.remote.dto.UpdatePasswordRequestDto
import com.example.agroclima.data.remote.dto.UpdatePasswordResponseDto
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT

interface UserApi {
    @Headers("X-Public: true")
    @POST("users")
    suspend fun register(@Body request: RegisterRequestDto): RegisterResponseDto

    @GET("users/me")
    suspend fun getProfile(): ProfileEnvelopeDto

    @PATCH("users/me")
    suspend fun updateProfile(@Body changes: JsonObject): ProfileEnvelopeDto

    @PUT("users/me/password")
    suspend fun updatePassword(
        @Body request: UpdatePasswordRequestDto
    ): UpdatePasswordResponseDto

    @PUT("users/me/location")
    suspend fun updateLocation(
        @Body request: UpdateLocationRequestDto
    ): UpdateLocationResponseDto

    @GET("users/me/alert-preferences")
    suspend fun getAlertPreferences(): AlertPreferencesEnvelopeDto

    @PATCH("users/me/alert-preferences")
    suspend fun updateAlertPreferences(
        @Body changes: JsonObject
    ): AlertPreferencesEnvelopeDto
}
