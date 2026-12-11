package com.example.agroclima.data.remote.api

import com.example.agroclima.data.remote.dto.CreatePlantsEnvelopeDto
import com.example.agroclima.data.remote.dto.CreatePlantsRequestDto
import com.example.agroclima.data.remote.dto.PlantDetailEnvelopeDto
import com.example.agroclima.data.remote.dto.PlantListEnvelopeDto
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface PlantApi {
    @GET("crops/{cropId}/plants")
    suspend fun listPlants(
        @Path("cropId") cropId: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("health") health: String?,
        @Query("type") type: String?
    ): PlantListEnvelopeDto

    @POST("crops/{cropId}/plants")
    suspend fun createPlants(
        @Path("cropId") cropId: String,
        @Body request: CreatePlantsRequestDto
    ): CreatePlantsEnvelopeDto

    @GET("plants/{plantId}")
    suspend fun getPlant(
        @Path("plantId") plantId: String
    ): PlantDetailEnvelopeDto

    @PATCH("plants/{plantId}")
    suspend fun updatePlant(
        @Path("plantId") plantId: String,
        @Body changes: JsonObject
    ): PlantDetailEnvelopeDto

    @HTTP(method = "DELETE", path = "plants/{plantId}", hasBody = false)
    suspend fun deletePlant(
        @Path("plantId") plantId: String
    )
}
