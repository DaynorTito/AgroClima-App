package com.example.agroclima.data.remote.dto

import com.example.agroclima.data.remote.JsonProvider
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Test

class PlantRequestSerializationTest {
    @Test
    fun unselectedSpeciesIsOmittedFromCreateRequest() {
        val request = AddPlantsRequestDto(
            plants = listOf(
                AddPlantDto(
                    name = "Tomato",
                    type = "Herbal"
                )
            )
        )

        assertEquals(
            """{"plants":[{"name":"Tomato","type":"Herbal"}]}""",
            JsonProvider.json.encodeToString(request)
        )
    }
}
