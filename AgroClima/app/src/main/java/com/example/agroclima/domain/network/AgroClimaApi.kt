package com.example.agroclima.domain.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AgroClimaApi {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("users")
    suspend fun register(@Body request: RegistrationRequest): Response<IdentityResponse>
}