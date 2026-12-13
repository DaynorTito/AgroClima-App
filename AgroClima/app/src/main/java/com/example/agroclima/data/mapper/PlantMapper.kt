package com.example.agroclima.data.mapper

import com.example.agroclima.data.local.db.entity.PlantCacheEntity
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.remote.dto.EnvironmentRequirementsDto
import com.example.agroclima.data.remote.dto.PlantPhotoDto
import com.example.agroclima.data.remote.dto.PlantDto
import com.example.agroclima.domain.model.CropPlant
import com.example.agroclima.domain.model.EnvironmentRequirements
import com.example.agroclima.domain.model.Health
import com.example.agroclima.domain.model.Photo
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.time.Instant

internal fun PlantDto.toEntity(fetchedAt: Long): PlantCacheEntity =
    PlantCacheEntity(
        id = id,
        cropId = cropId,
        name = name,
        description = description,
        type = type,
        age = age,
        locationLatitude = locationLatitude,
        locationLongitude = locationLongitude,
        health = health,
        speciesId = speciesId,
        speciesCommonName = species?.commonName,
        speciesScientificName = species?.scientificName,
        environmentRequirementsJson = environmentRequirements?.let(JsonProvider.json::encodeToString),
        photosJson = JsonProvider.json.encodeToString(photos),
        createdAt = createdAt,
        lastUpdated = lastUpdated,
        fetchedAt = fetchedAt,
        thumbnailUrl = thumbnailUrl ?: photos.firstOrNull()?.url
    )

internal fun PlantCacheEntity.toDomain(): CropPlant {
    val requirements = environmentRequirementsJson?.let {
        JsonProvider.json.decodeFromString<EnvironmentRequirementsDto>(it).toDomain()
    }
    val photos = photosJson?.let {
        JsonProvider.json.decodeFromString<List<PlantPhotoDto>>(it).map(PlantPhotoDto::toDomain)
    }.orEmpty()
    return CropPlant(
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
        speciesCommonName = speciesCommonName,
        speciesScientificName = speciesScientificName,
        environmentRequirements = requirements,
        photos = photos,
        createdAt = Instant.parse(createdAt),
        lastUpdated = Instant.parse(lastUpdated),
        thumbnailUrl = thumbnailUrl ?: photos.firstOrNull()?.url
    )
}

internal fun PlantDto.toDomain(): CropPlant = toEntity(0L).toDomain()

internal fun EnvironmentRequirementsDto.toDomain() = EnvironmentRequirements(
    temperatureMinC = temperatureMinC,
    temperatureMaxC = temperatureMaxC,
    humidityMinPercent = humidityMinPercent,
    humidityMaxPercent = humidityMaxPercent,
    precipitationMinMm = precipitationMinMm,
    precipitationMaxMm = precipitationMaxMm
)

private fun PlantPhotoDto.toDomain() = Photo(
    id = id,
    url = url,
    createdAt = Instant.parse(timestamp())
)
