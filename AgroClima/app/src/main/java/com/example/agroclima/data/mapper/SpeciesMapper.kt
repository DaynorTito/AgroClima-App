package com.example.agroclima.data.mapper

import com.example.agroclima.data.remote.dto.PlantCareDto
import com.example.agroclima.data.remote.dto.SpeciesSummaryDto
import com.example.agroclima.domain.model.PlantCare
import com.example.agroclima.domain.model.SpeciesSummary

fun SpeciesSummaryDto.toDomain(): SpeciesSummary =
    SpeciesSummary(
        id = id,
        commonName = commonName,
        scientificName = scientificName,
        category = category
    )

fun PlantCareDto.toDomain(): PlantCare =
    PlantCare(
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
