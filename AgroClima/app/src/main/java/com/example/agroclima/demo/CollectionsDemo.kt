package com.example.agroclima.demo

import com.example.agroclima.data.mock.CropMockData
import com.example.agroclima.data.mock.PlantMockData
import com.example.agroclima.data.mock.SpeciesMockData
import com.example.agroclima.domain.model.Health
import com.example.agroclima.domain.model.Plant

object CollectionsDemo {

    fun run(log: (String) -> Unit) {
        demonstrateList(log)
        demonstrateMutableList(log)
        demonstrateMap(log)
    }

    private fun demonstrateList(log: (String) -> Unit) {
        log("=== LIST (immutable) ===")

        log("Sizes: species ${SpeciesMockData.allSpecies.size}, " +
                "crops ${CropMockData.allCrops.size}, " +
                "plants ${PlantMockData.allPlants.size}")

        SpeciesMockData.allSpecies.forEach { species ->
            log("${species.commonName} (${species.tempMinC}C to ${species.tempMaxC}C)")
        }

        val frostTolerant = SpeciesMockData.allSpecies.filter { it.tempMinC <= 4.0 }
        log("Frost-tolerant species (tempMinC <= 4.0): " +
                frostTolerant.joinToString { it.commonName })

        val foundSpecies = SpeciesMockData.allSpecies
            .firstOrNull { it.commonName.equals("Quinoa", ignoreCase = true) }
        if (foundSpecies != null) {
            log("Search \"Quinoa\": found ${foundSpecies.id}")
        } else {
            log("Search \"Quinoa\": Quinoa not found in catalog")
        }

        val notFound = SpeciesMockData.allSpecies
            .firstOrNull { it.commonName.equals("Banana", ignoreCase = true) }
        log("Search \"Banana\": ${notFound?.commonName ?: "Banana not found in catalog"}")

        val unhealthyCrops = CropMockData.allCrops.filter { it.health != Health.Healthy }
        log("Crops that are not healthy: " + unhealthyCrops.joinToString { it.name })

        val warningPlants = PlantMockData.allPlants.filter { it.health == Health.Warning }
        log("Plants in Warning: " + warningPlants.joinToString { it.name })

        val independentPlants = PlantMockData.allPlants.filter { it.cropId == null }
        log("Independent plants: " + independentPlants.joinToString { it.name })
    }

    private fun demonstrateMutableList(log: (String) -> Unit) {
        log("=== MUTABLELIST ===")

        val monitored = SpeciesMockData.monitoredSpecies()

        log("Monitored species initial: " +
                "${monitored.joinToString { it.commonName }} (size ${monitored.size})")

        monitored.add(SpeciesMockData.oca)
        monitored.add(SpeciesMockData.lettuce)
        log("After adding Oca and Lettuce: size ${monitored.size}")

        val removedMaize = monitored.remove(SpeciesMockData.maize)
        log("Remove Maize: $removedMaize (size ${monitored.size})")

        val removedTomato = monitored.remove(SpeciesMockData.tomato)
        log("Remove Tomato: $removedTomato (size ${monitored.size})")

        log("Monitored species final: " + monitored.joinToString { it.commonName })

        val gardenPlants = PlantMockData.vegetableGardenPlants()

        log("Garden plants initial: " +
                "${gardenPlants.joinToString { it.name }} (size ${gardenPlants.size})")

        val chardPatch = Plant(
            id = "plant-0009",
            name = "Chard patch",
            type = "Herbal",
            age = 1,
            description = "Swiss chard patch added to the family vegetable garden.",
            locationLatitude = CropMockData.vegetableGarden.locationLatitude,
            locationLongitude = CropMockData.vegetableGarden.locationLongitude,
            health = Health.Healthy,
            cropId = "crop-0003",
            speciesId = null,
            createdBy = "user-0001"
        )
        gardenPlants.add(chardPatch)
        log("After adding Chard patch: size ${gardenPlants.size}")

        val removedTomato007 = gardenPlants.removeAll { it.id == "plant-0007" }
        log("Remove plant-0007: $removedTomato007 (size ${gardenPlants.size})")

        val removedMissing = gardenPlants.removeAll { it.id == "plant-9999" }
        log("Remove plant-9999: $removedMissing (size ${gardenPlants.size})")

        log("Garden plants final: " + gardenPlants.joinToString { it.name })
    }

    private fun demonstrateMap(log: (String) -> Unit) {
        log("=== MAP ===")

        val oca = SpeciesMockData.speciesById["sp-0004"]
        log("sp-0004 -> ${oca?.commonName} (${oca?.scientificName})")

        val missing = SpeciesMockData.speciesById["sp-9999"]
        log(missing?.commonName ?: "No species found for id sp-9999")

        log("Contains sp-0001: ${SpeciesMockData.speciesById.containsKey("sp-0001")}")

        SpeciesMockData.speciesById.forEach { (key, species) ->
            log("$key -> ${species.commonName}")
        }

        val partialShade = SpeciesMockData.speciesById
            .filterValues { it.sunlight == "Partial shade" }
        partialShade.forEach { (key, species) ->
            log("Species needing partial shade: $key -> ${species.commonName}")
        }

        val potatoPlot = CropMockData.cropById["crop-0002"]
        log("crop-0002 -> ${potatoPlot?.name} (${potatoPlot?.health})")

        val unhealthyCrops = CropMockData.cropById.filterValues { it.health != Health.Healthy }
        log("Crops that are not healthy: " + unhealthyCrops.keys.joinToString())

        PlantMockData.plantsByCropId.forEach { (cropId, plants) ->
            val cropName = CropMockData.cropById[cropId]?.name ?: cropId
            log("$cropName: ${plants.size} plants")
        }

        val crop001Plants = PlantMockData.plantsByCropId["crop-0001"] ?: emptyList()
        crop001Plants.forEach { plant ->
            val speciesName = plant.speciesId
                ?.let { SpeciesMockData.speciesById[it]?.commonName }
                ?: "no species linked"
            log("${plant.name} -> $speciesName")
        }
    }
}
