package com.example.agroclima.data.remote.api

import com.example.agroclima.data.remote.dto.CropClimateAlertsDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AlertApi {
    @GET("crops/{cropId}/alerts")
    suspend fun getCropAlerts(
        @Path("cropId") cropId: String,
        @Query("days") days: Int
    ): CropClimateAlertsDto
}
