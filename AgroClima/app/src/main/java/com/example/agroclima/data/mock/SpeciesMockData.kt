package com.example.agroclima.data.mock

import com.example.agroclima.domain.model.Species

// ALL VALUES ARE ILLUSTRATIVE ONLY – not validated agronomic data.
object SpeciesMockData {

    val quinoa = Species(
        id = "sp-0001",
        commonName = "Quinoa",
        scientificName = "Chenopodium quinoa",
        tempMinC = 5.0,
        tempMaxC = 28.0,
        humidityMin = 40,
        humidityMax = 70,
        wateringIntervalDays = 7,
        sunlight = "Full sun",
        dataSource = "Mock data - illustrative values"
    )

    val potato = Species(
        id = "sp-0002",
        commonName = "Potato",
        scientificName = "Solanum tuberosum",
        tempMinC = 4.0,
        tempMaxC = 24.0,
        humidityMin = 60,
        humidityMax = 85,
        wateringIntervalDays = 4,
        sunlight = "Full sun",
        dataSource = "Mock data - illustrative values"
    )

    val maize = Species(
        id = "sp-0003",
        commonName = "Maize",
        scientificName = "Zea mays",
        tempMinC = 10.0,
        tempMaxC = 32.0,
        humidityMin = 50,
        humidityMax = 80,
        wateringIntervalDays = 5,
        sunlight = "Full sun",
        dataSource = "Mock data - illustrative values"
    )

    val oca = Species(
        id = "sp-0004",
        commonName = "Oca",
        scientificName = "Oxalis tuberosa",
        tempMinC = 2.0,
        tempMaxC = 22.0,
        humidityMin = 55,
        humidityMax = 80,
        wateringIntervalDays = 5,
        sunlight = "Full sun",
        dataSource = "Mock data - illustrative values"
    )

    val favaBean = Species(
        id = "sp-0005",
        commonName = "Fava bean",
        scientificName = "Vicia faba",
        tempMinC = 3.0,
        tempMaxC = 25.0,
        humidityMin = 50,
        humidityMax = 75,
        wateringIntervalDays = 6,
        sunlight = "Full sun",
        dataSource = "Mock data - illustrative values"
    )

    val tomato = Species(
        id = "sp-0006",
        commonName = "Tomato",
        scientificName = "Solanum lycopersicum",
        tempMinC = 12.0,
        tempMaxC = 30.0,
        humidityMin = 60,
        humidityMax = 80,
        wateringIntervalDays = 2,
        sunlight = "Full sun",
        dataSource = "Mock data - illustrative values"
    )

    val lettuce = Species(
        id = "sp-0007",
        commonName = "Lettuce",
        scientificName = "Lactuca sativa",
        tempMinC = 7.0,
        tempMaxC = 24.0,
        humidityMin = 60,
        humidityMax = 80,
        wateringIntervalDays = 2,
        sunlight = "Partial shade",
        dataSource = "Mock data - illustrative values"
    )

    val amaranth = Species(
        id = "sp-0008",
        commonName = "Amaranth (Kiwicha)",
        scientificName = "Amaranthus caudatus",
        tempMinC = 8.0,
        tempMaxC = 30.0,
        humidityMin = 40,
        humidityMax = 70,
        wateringIntervalDays = 7,
        sunlight = "Full sun",
        dataSource = "Mock data - illustrative values"
    )

    val allSpecies: List<Species> = listOf(
        quinoa, potato, maize, oca, favaBean, tomato, lettuce, amaranth
    )

    val speciesById: Map<String, Species> = mapOf(
        "sp-0001" to quinoa,
        "sp-0002" to potato,
        "sp-0003" to maize,
        "sp-0004" to oca,
        "sp-0005" to favaBean,
        "sp-0006" to tomato,
        "sp-0007" to lettuce,
        "sp-0008" to amaranth
    )

    /** Returns a new mutable watch list on every call – no shared state between callers. */
    fun monitoredSpecies(): MutableList<Species> = mutableListOf(quinoa, potato, maize)
}
