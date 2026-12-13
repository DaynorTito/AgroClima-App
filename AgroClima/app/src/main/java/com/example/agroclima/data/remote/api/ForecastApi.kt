package com.example.agroclima.data.remote.api

import com.example.agroclima.data.remote.dto.ForecastEnvelopeDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ForecastApi {
    @GET("users/me/forecast")
    suspend fun getUserForecast(@Query("range") range: String): ForecastEnvelopeDto

    @GET("crops/{cropId}/forecast")
    suspend fun getCropForecast(
        @Path("cropId") cropId: String,
        @Query("range") range: String
    ): ForecastEnvelopeDto
}
