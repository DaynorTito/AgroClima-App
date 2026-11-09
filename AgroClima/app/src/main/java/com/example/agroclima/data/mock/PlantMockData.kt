package com.example.agroclima.data.mock

import com.example.agroclima.data.mock.CropMockData.potatoPlot
import com.example.agroclima.data.mock.CropMockData.quinoaField
import com.example.agroclima.data.mock.CropMockData.vegetableGarden
import com.example.agroclima.domain.model.Health
import com.example.agroclima.domain.model.Plant

object PlantMockData {

    val quinoaRowA = Plant(
        id = "plant-0001",
        name = "Quinoa row A",
        description = "First quinoa row sown in the northern section of the field.",
        type = "Grain",
        age = 3,
        locationLatitude = quinoaField.locationLatitude,
        locationLongitude = quinoaField.locationLongitude,
        health = Health.Healthy,
        cropId = "crop-0001",
        speciesId = "sp-0001",
        createdBy = "user-0001"
    )

    val amaranthRowB = Plant(
        id = "plant-0002",
        name = "Amaranth row B",
        description = "Kiwicha amaranth row adjacent to the quinoa rows.",
        type = "Grain",
        age = 2,
        locationLatitude = quinoaField.locationLatitude,
        locationLongitude = quinoaField.locationLongitude,
        health = Health.Healthy,
        cropId = "crop-0001",
        speciesId = "sp-0008",
        createdBy = "user-0001"
    )

    val potatoBed1 = Plant(
        id = "plant-0003",
        name = "Potato bed 1",
        description = "Main potato bed at high altitude on the Altiplano.",
        type = "Tuber",
        age = 4,
        locationLatitude = potatoPlot.locationLatitude,
        locationLongitude = potatoPlot.locationLongitude,
        health = Health.Monitoring,
        cropId = "crop-0002",
        speciesId = "sp-0002",
        createdBy = "user-0001"
    )

    val ocaBed2 = Plant(
        id = "plant-0004",
        name = "Oca bed 2",
        description = "Oca tuber bed growing alongside the potato bed.",
        type = "Tuber",
        age = 5,
        locationLatitude = potatoPlot.locationLatitude,
        locationLongitude = potatoPlot.locationLongitude,
        health = Health.Healthy,
        cropId = "crop-0002",
        speciesId = "sp-0004",
        createdBy = "user-0001"
    )

    val favaBeanRow = Plant(
        id = "plant-0005",
        name = "Fava bean row",
        description = "Fava bean row used for nitrogen fixation and food.",
        type = "Legume",
        age = 3,
        locationLatitude = potatoPlot.locationLatitude,
        locationLongitude = potatoPlot.locationLongitude,
        health = Health.Monitoring,
        cropId = "crop-0002",
        speciesId = "sp-0005",
        createdBy = "user-0001"
    )

    val lettucePatch = Plant(
        id = "plant-0006",
        name = "Lettuce patch",
        description = "Lettuce patch grown in partial shade for the family table.",
        type = "Herbal",
        age = 1,
        locationLatitude = vegetableGarden.locationLatitude,
        locationLongitude = vegetableGarden.locationLongitude,
        health = Health.Warning,
        cropId = "crop-0003",
        speciesId = "sp-0007",
        createdBy = "user-0001"
    )

    val tomatoVine = Plant(
        id = "plant-0007",
        name = "Tomato vine",
        description = "Tomato vine trellised along the garden fence.",
        type = "Herbal",
        age = 2,
        locationLatitude = vegetableGarden.locationLatitude,
        locationLongitude = vegetableGarden.locationLongitude,
        health = Health.Warning,
        cropId = "crop-0003",
        speciesId = "sp-0006",
        createdBy = "user-0001"
    )

    val backyardMaize = Plant(
        id = "plant-0008",
        name = "Backyard maize",
        description = "Maize planted independently in the backyard for household consumption.",
        type = "Grain",
        age = 6,
        locationLatitude = -17.3900,
        locationLongitude = -66.1600,
        health = Health.Healthy,
        cropId = null,
        speciesId = "sp-0003",
        createdBy = "user-0001"
    )

    val allPlants: List<Plant> = listOf(
        quinoaRowA, amaranthRowB, potatoBed1, ocaBed2,
        favaBeanRow, lettucePatch, tomatoVine, backyardMaize
    )

    val plantsByCropId: Map<String, List<Plant>> = mapOf(
        "crop-0001" to listOf(quinoaRowA, amaranthRowB),
        "crop-0002" to listOf(potatoBed1, ocaBed2, favaBeanRow),
        "crop-0003" to listOf(lettucePatch, tomatoVine)
    )

    fun vegetableGardenPlants(): MutableList<Plant> = mutableListOf(lettucePatch, tomatoVine)
}
