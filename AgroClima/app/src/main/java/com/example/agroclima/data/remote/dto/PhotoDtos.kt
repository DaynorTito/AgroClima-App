package com.example.agroclima.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class PhotoDto(
    val id: String,
    val url: String,
    val createdAt: String
)

@Serializable
data class PhotoEnvelopeDto(
    val photos: List<PhotoDto>
)
