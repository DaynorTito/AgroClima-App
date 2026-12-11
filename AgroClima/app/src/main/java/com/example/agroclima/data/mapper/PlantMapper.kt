package com.example.agroclima.data.mapper

import com.example.agroclima.data.local.db.entity.PlantCacheEntity
import com.example.agroclima.data.remote.dto.CropPlantDto
import com.example.agroclima.data.remote.dto.PlantDetailDto
import com.example.agroclima.data.remote.dto.PlantPhotoDto
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.domain.model.Health
import com.example.agroclima.domain.model.ManagedPlantDetail
import com.example.agroclima.domain.model.ManagedPlantPhoto
import com.example.agroclima.domain.model.ManagedPlantSummary
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.time.Instant

fun CropPlantDto.toEntity(fetchedAt: Long): PlantCacheEntity =
    PlantCacheEntity(
        id = id,
        cropId = cropId,
        name = name,
        description = description,
        type = type,
        age = age,
        locationLatitude = locationLatitude,
        locationLongitude = locationLongitude,
        health = Health.fromApi(health).name,
        speciesId = speciesId,
        environmentRequirementsJson = environmentRequirements?.let {
            JsonProvider.json.encodeToString(it)
        },
        photosJson = null,
        createdAt = createdAt,
        lastUpdated = lastUpdated,
        fetchedAt = fetchedAt
    )

fun PlantDetailDto.toEntity(fetchedAt: Long): PlantCacheEntity =
    PlantCacheEntity(
        id = id,
        cropId = cropId,
        name = name,
        description = description,
        type = type,
        age = age,
        locationLatitude = locationLatitude,
        locationLongitude = locationLongitude,
        health = Health.fromApi(health).name,
        speciesId = speciesId,
        environmentRequirementsJson = environmentRequirements?.let {
            JsonProvider.json.encodeToString(it)
        },
        photosJson = JsonProvider.json.encodeToString(photos),
        createdAt = createdAt,
        lastUpdated = lastUpdated,
        fetchedAt = fetchedAt
    )

fun PlantCacheEntity.toSummary(): ManagedPlantSummary =
    ManagedPlantSummary(
        id = id,
        cropId = cropId,
        name = name,
        description = description,
        type = type,
        age = age,
        locationLatitude = locationLatitude,
        locationLongitude = locationLongitude,
        health = Health.fromApi(health),
        speciesId = speciesId,
        environmentRequirements = environmentRequirementsJson?.let {
            JsonProvider.json.decodeFromString<Map<String, Double>>(it)
        },
        createdAt = Instant.parse(createdAt),
        lastUpdated = Instant.parse(lastUpdated)
    )

fun PlantCacheEntity.toDetail(): ManagedPlantDetail =
    ManagedPlantDetail(
        id = id,
        cropId = cropId,
        name = name,
        description = description,
        type = type,
        age = age,
        locationLatitude = locationLatitude,
        locationLongitude = locationLongitude,
        health = Health.fromApi(health),
        speciesId = speciesId,
        environmentRequirements = environmentRequirementsJson?.let {
            JsonProvider.json.decodeFromString<Map<String, Double>>(it)
        },
        photos = photosJson?.let {
            JsonProvider.json.decodeFromString<List<PlantPhotoDto>>(it)
                .map { photo -> photo.toDomain() }
        } ?: emptyList(),
        createdAt = Instant.parse(createdAt),
        lastUpdated = Instant.parse(lastUpdated)
    )

fun PlantPhotoDto.toDomain(): ManagedPlantPhoto =
    ManagedPlantPhoto(
        id = id,
        url = url,
        createdAt = Instant.parse(createdAt)
    )
