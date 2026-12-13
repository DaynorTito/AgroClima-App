package com.example.agroclima.data.remote.api

import com.example.agroclima.data.remote.dto.AddPlantsRequestDto
import com.example.agroclima.data.remote.dto.AddPlantsResponseDto
import com.example.agroclima.data.remote.dto.PlantEnvelopeDto
import com.example.agroclima.data.remote.dto.PlantListResponseDto
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface PlantApi {
    @GET("crops/{cropId}/plants")
    suspend fun getCropPlants(
        @Path("cropId") cropId: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int
    ): PlantListResponseDto

    @POST("crops/{cropId}/plants")
    suspend fun addCropPlants(
        @Path("cropId") cropId: String,
        @Body request: AddPlantsRequestDto
    ): AddPlantsResponseDto

    @GET("plants/{plantId}")
    suspend fun getPlant(@Path("plantId") plantId: String): PlantEnvelopeDto

    @PATCH("plants/{plantId}")
    suspend fun updatePlant(
        @Path("plantId") plantId: String,
        @Body changes: JsonObject
    ): PlantEnvelopeDto

    @DELETE("plants/{plantId}")
    suspend fun deletePlant(@Path("plantId") plantId: String)
}
