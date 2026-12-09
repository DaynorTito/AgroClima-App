package com.example.agroclima.data.remote

import kotlinx.serialization.serializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

class PatchBodyBuilder internal constructor() {
    private val fields = linkedMapOf<String, JsonElement>()

    inline fun <reified T : Any> set(field: String, value: T) {
        put(field, JsonProvider.json.encodeToJsonElement(serializer<T>(), value))
    }

    fun setNull(field: String) {
        put(field, JsonNull)
    }

    @PublishedApi
    internal fun put(field: String, value: JsonElement) {
        require(field.isNotBlank()) { "PATCH field name must not be blank." }
        fields[field] = value
    }

    internal fun build(): JsonObject = JsonObject(fields)
}

fun patchBody(block: PatchBodyBuilder.() -> Unit): JsonObject =
    PatchBodyBuilder().apply(block).build()
