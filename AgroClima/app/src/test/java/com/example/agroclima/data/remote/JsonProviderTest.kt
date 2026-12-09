package com.example.agroclima.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Test

class JsonProviderTest {
    @Test
    fun ignoresUnknownKeysAndUsesNullableDefaults() {
        val result = JsonProvider.json.decodeFromString<OptionalPayload>(
            """{"name":"Field","extra":true}"""
        )

        assertEquals(OptionalPayload(name = "Field"), result)
    }

    @Test
    fun omitsNullAndDefaultValuesWhenEncoding() {
        val encoded = JsonProvider.json.encodeToString(
            OptionalPayload(name = "Field")
        )

        assertEquals("""{"name":"Field"}""", encoded)
    }

    @Serializable
    private data class OptionalPayload(
        val name: String,
        val description: String? = null,
        val active: Boolean = false
    )
}
