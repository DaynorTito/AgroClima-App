package com.example.agroclima.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class CropListResponseDto(
    val crops: List<CropSummaryDto>,
    val pagination: PaginationDto
)

@Serializable
data class PaginationDto(
    val page: Int,
    val limit: Int,
    val total: Int
)

@Serializable
data class CropSummaryDto(
    val id: String,
    val name: String,
    val health: String,
    val plantCount: Int,
    val role: String,
    val createdAt: String,
    val lastUpdated: String,
    val thumbnailUrl: String?
)

@Serializable
data class CropEnvelopeDto(
    val crop: CropDetailDto
)

@Serializable
data class CropDetailDto(
    val id: String,
    val name: String,
    val description: String?,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: String,
    val plants: List<String>,
    val users: List<String>,
    val activeAlerts: Int,
    val createdAt: String,
    val lastUpdated: String,
    val role: String,
    val photos: List<CropPhotoDto>
)

@Serializable
data class CropPhotoDto(
    val id: String,
    val url: String,
    val createdAt: String
)

@Serializable
data class CreateCropRequestDto(
    val name: String,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val description: String? = null
)

@Serializable
data class CreateCropResponseDto(
    val crop: CreatedCropDto
)

@Serializable
data class CreatedCropDto(
    val id: String,
    val name: String,
    val health: String
)

@Serializable
data class UpdateCropLocationRequestDto(
    val locationLatitude: Double,
    val locationLongitude: Double
)

@Serializable
data class UpdateCropLocationResponseDto(
    val crop: UpdatedCropLocationDto
)

@Serializable
data class UpdatedCropLocationDto(
    val id: String,
    val locationLatitude: Double,
    val locationLongitude: Double
)
