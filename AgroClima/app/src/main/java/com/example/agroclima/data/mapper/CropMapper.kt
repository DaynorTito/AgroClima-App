package com.example.agroclima.data.mapper

import com.example.agroclima.data.local.db.entity.CropCacheEntity
import com.example.agroclima.data.local.db.entity.CropDraftEntity
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.remote.dto.CropDetailDto
import com.example.agroclima.data.remote.dto.CropPhotoDto
import com.example.agroclima.data.remote.dto.CropSummaryDto
import com.example.agroclima.domain.model.CropDetail
import com.example.agroclima.domain.model.CropDraft
import com.example.agroclima.domain.model.CropPhoto
import com.example.agroclima.domain.model.CropRole
import com.example.agroclima.domain.model.CropSummary
import com.example.agroclima.domain.model.Health
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.time.Instant

internal fun CropSummaryDto.toEntity(fetchedAt: Long) = CropCacheEntity(
    id = id,
    name = name,
    description = null,
    locationLatitude = null,
    locationLongitude = null,
    health = health,
    plantCount = plantCount,
    role = role,
    createdAt = createdAt,
    lastUpdated = lastUpdated,
    thumbnailUrl = thumbnailUrl,
    activeAlerts = null,
    photosJson = null,
    fetchedAt = fetchedAt
)

internal fun CropDetailDto.toEntity(fetchedAt: Long) = CropCacheEntity(
    id = id,
    name = name,
    description = description,
    locationLatitude = locationLatitude,
    locationLongitude = locationLongitude,
    health = health,
    plantCount = plants.size,
    role = role,
    createdAt = createdAt,
    lastUpdated = lastUpdated,
    thumbnailUrl = photos.firstOrNull()?.url,
    activeAlerts = activeAlerts,
    photosJson = JsonProvider.json.encodeToString(
        ListSerializer(CropPhotoDto.serializer()),
        photos
    ),
    fetchedAt = fetchedAt
)

internal fun CropCacheEntity.toSummary() = CropSummary(
    id = id,
    name = name,
    health = parseHealth(health),
    plantCount = plantCount,
    role = CropRole.fromApi(role),
    createdAt = Instant.parse(createdAt),
    lastUpdated = Instant.parse(lastUpdated),
    thumbnailUrl = thumbnailUrl
)

internal fun CropDetailDto.toDomain() = CropDetail(
    id = id,
    name = name,
    description = description,
    locationLatitude = locationLatitude,
    locationLongitude = locationLongitude,
    health = parseHealth(health),
    plantIds = plants,
    userIds = users,
    activeAlerts = activeAlerts,
    createdAt = Instant.parse(createdAt),
    lastUpdated = Instant.parse(lastUpdated),
    role = CropRole.fromApi(role),
    photos = photos.map(CropPhotoDto::toDomain)
)

internal fun CropCacheEntity.toDetailOrNull(): CropDetail? {
    val latitude = locationLatitude ?: return null
    val longitude = locationLongitude ?: return null
    return CropDetail(
        id = id,
        name = name,
        description = description,
        locationLatitude = latitude,
        locationLongitude = longitude,
        health = parseHealth(health),
        plantIds = emptyList(),
        userIds = emptyList(),
        activeAlerts = activeAlerts ?: 0,
        createdAt = Instant.parse(createdAt),
        lastUpdated = Instant.parse(lastUpdated),
        role = CropRole.fromApi(role),
        photos = photosJson
            ?.let {
                JsonProvider.json.decodeFromString(
                    ListSerializer(CropPhotoDto.serializer()),
                    it
                )
            }
            .orEmpty()
            .map(CropPhotoDto::toDomain),
        plantCount = plantCount
    )
}

private fun CropPhotoDto.toDomain() = CropPhoto(
    id = id,
    url = url,
    createdAt = Instant.parse(createdAt)
)

internal fun CropDraftEntity.toDomain() = CropDraft(
    id = id,
    name = name,
    description = description,
    latitude = latitude,
    longitude = longitude,
    updatedAt = Instant.ofEpochMilli(updatedAt)
)

private fun parseHealth(value: String): Health =
    Health.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        ?: throw IllegalArgumentException("Unsupported crop health: $value")
