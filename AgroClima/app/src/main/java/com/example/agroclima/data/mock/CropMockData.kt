package com.example.agroclima.data.mock

import com.example.agroclima.domain.model.Crop
import com.example.agroclima.domain.model.Health

// ALL VALUES ARE ILLUSTRATIVE ONLY – not validated agronomic data.
object CropMockData {

    val quinoaField = Crop(
        id = "crop-0001",
        name = "Cochabamba Quinoa Field",
        description = "Quinoa and amaranth plots in the valley",
        ownerId = "user-0001",
        locationLatitude = -17.3935,
        locationLongitude = -66.1570,
        health = Health.Healthy
    )

    val potatoPlot = Crop(
        id = "crop-0002",
        name = "Altiplano Potato Plot",
        description = "Potato, oca and fava bean at high altitude",
        ownerId = "user-0001",
        locationLatitude = -16.5000,
        locationLongitude = -68.1500,
        health = Health.Monitoring
    )

    val vegetableGarden = Crop(
        id = "crop-0003",
        name = "Family Vegetable Garden",
        description = "Lettuce and tomato for family use",
        ownerId = "user-0001",
        locationLatitude = -17.3800,
        locationLongitude = -66.1500,
        health = Health.Warning
    )

    val allCrops: List<Crop> = listOf(quinoaField, potatoPlot, vegetableGarden)

    val cropById: Map<String, Crop> = mapOf(
        "crop-0001" to quinoaField,
        "crop-0002" to potatoPlot,
        "crop-0003" to vegetableGarden
    )
}
