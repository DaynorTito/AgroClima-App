package com.example.agroclima.data.mapper

import com.example.agroclima.data.local.db.entity.PlantCareEntity
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.remote.dto.PlantCareDto
import com.example.agroclima.data.remote.dto.SpeciesDto
import com.example.agroclima.domain.model.CachedPlantCare
import com.example.agroclima.domain.model.PlantCare
import com.example.agroclima.domain.model.SpeciesCatalogItem
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

internal fun SpeciesDto.toDomain() = SpeciesCatalogItem(
    id = id,
    commonName = commonName,
    scientificName = scientificName,
    category = category
)

internal fun PlantCareDto.toDomain() = PlantCare(
    temperatureMinC = temperatureMinC,
    temperatureMaxC = temperatureMaxC,
    humidityMinPercent = humidityMinPercent,
    humidityMaxPercent = humidityMaxPercent,
    wateringIntervalDays = wateringIntervalDays,
    sunlight = sunlight,
    notes = notes,
    source = source,
    sourceRef = sourceRef
)

internal fun PlantCareEntity.toDomain() = CachedPlantCare(
    care = JsonProvider.json.decodeFromString<PlantCare>(json),
    fetchedAtMillis = fetchedAt
)

internal fun PlantCare.toCacheJson(): String = JsonProvider.json.encodeToString(this)
