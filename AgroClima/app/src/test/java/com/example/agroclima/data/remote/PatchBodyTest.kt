package com.example.agroclima.data.remote

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertFalse
import org.junit.Test

class PatchBodyTest {
    @Test
    fun distinguishesOmittedValueAndExplicitNullFields() {
        val body = patchBody {
            set("name", "North field")
            set("active", true)
            setNull("description")
        }

        assertEquals(JsonPrimitive("North field"), body["name"])
        assertEquals(JsonPrimitive(true), body["active"])
        assertEquals(JsonNull, body["description"])
        assertFalse(body.containsKey("city"))

        val encoded = JsonProvider.json.encodeToString(JsonObject.serializer(), body)
        assertEquals(
            JsonObject(
                mapOf(
                    "name" to JsonPrimitive("North field"),
                    "active" to JsonPrimitive(true),
                    "description" to JsonNull
                )
            ),
            JsonProvider.json.parseToJsonElement(encoded).jsonObject
        )
    }

    @Test
    fun rejectsBlankFieldNames() {
        assertThrows(IllegalArgumentException::class.java) {
            patchBody { set(" ", "value") }
        }
    }
}
