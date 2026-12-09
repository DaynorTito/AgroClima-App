package com.example.agroclima.data.remote.api

import com.example.agroclima.data.remote.dto.CropEnvelopeDto
import com.example.agroclima.data.remote.dto.CropListResponseDto
import com.example.agroclima.data.remote.dto.CreateCropRequestDto
import com.example.agroclima.data.remote.dto.CreateCropResponseDto
import com.example.agroclima.data.remote.dto.UpdateCropLocationRequestDto
import com.example.agroclima.data.remote.dto.UpdateCropLocationResponseDto
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface CropApi {
    @GET("crops")
    suspend fun getCrops(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("health") health: String?,
        @Query("q") query: String?,
        @Query("sort") sort: String
    ): CropListResponseDto

    @GET("crops/{cropId}")
    suspend fun getCrop(@Path("cropId") cropId: String): CropEnvelopeDto

    @POST("crops")
    suspend fun createCrop(@Body request: CreateCropRequestDto): CreateCropResponseDto

    @PATCH("crops/{cropId}")
    suspend fun updateCrop(
        @Path("cropId") cropId: String,
        @Body changes: JsonObject
    ): CropEnvelopeDto

    @PUT("crops/{cropId}/location")
    suspend fun updateCropLocation(
        @Path("cropId") cropId: String,
        @Body request: UpdateCropLocationRequestDto
    ): UpdateCropLocationResponseDto

    @HTTP(method = "DELETE", path = "crops/{cropId}", hasBody = false)
    suspend fun deleteCrop(
        @Path("cropId") cropId: String,
        @Query("deletePlants") deletePlants: Boolean
    )
}
