package com.example.agroclima.data.remote.api

import com.example.agroclima.data.remote.dto.PhotoEnvelopeDto
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface PhotoApi {
    @Multipart
    @POST("plants/{plantId}/photos")
    suspend fun uploadPlantPhotos(
        @Path("plantId") plantId: String,
        @Part photos: List<MultipartBody.Part>
    ): Response<PhotoEnvelopeDto>

    @DELETE("plants/{plantId}/photos/{photoId}")
    suspend fun deletePlantPhoto(
        @Path("plantId") plantId: String,
        @Path("photoId") photoId: String
    )

    @Multipart
    @POST("crops/{cropId}/photos")
    suspend fun uploadCropPhotos(
        @Path("cropId") cropId: String,
        @Part photos: List<MultipartBody.Part>
    ): Response<PhotoEnvelopeDto>

    @DELETE("crops/{cropId}/photos/{photoId}")
    suspend fun deleteCropPhoto(
        @Path("cropId") cropId: String,
        @Path("photoId") photoId: String
    )
}
