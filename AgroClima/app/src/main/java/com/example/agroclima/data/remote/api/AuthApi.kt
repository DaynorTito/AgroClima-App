package com.example.agroclima.data.remote.api

import com.example.agroclima.data.remote.dto.LoginRequestDto
import com.example.agroclima.data.remote.dto.LoginResponseDto
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

interface AuthApi {
    @Headers("X-Public: true")
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequestDto): LoginResponseDto
}
