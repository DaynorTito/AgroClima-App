package com.example.agroclima.data.local

import com.example.agroclima.domain.model.Crop
import com.example.agroclima.domain.model.Health
import com.example.agroclima.domain.model.Plant

internal fun Crop.toEntity() = CropEntity(
    id = id,
    name = name,
    description = description,
    ownerId = ownerId,
    locationLatitude = locationLatitude,
    locationLongitude = locationLongitude,
    health = health.name
)

internal fun CropEntity.toDomain() = Crop(
    id = id,
    name = name,
    description = description,
    ownerId = ownerId,
    locationLatitude = locationLatitude,
    locationLongitude = locationLongitude,
    health = Health.entries.firstOrNull { it.name == health } ?: Health.Healthy
)

internal fun Plant.toEntity() = PlantEntity(
    id = id,
    name = name,
    description = description,
    type = type,
    age = age,
    locationLatitude = locationLatitude,
    locationLongitude = locationLongitude,
    health = health.name,
    cropId = cropId,
    speciesId = speciesId,
    createdBy = createdBy
)

internal fun PlantEntity.toDomain() = Plant(
    id = id,
    name = name,
    description = description,
    type = type,
    age = age,
    locationLatitude = locationLatitude,
    locationLongitude = locationLongitude,
    health = Health.entries.firstOrNull { it.name == health } ?: Health.Healthy,
    cropId = cropId,
    speciesId = speciesId,
    createdBy = createdBy
)