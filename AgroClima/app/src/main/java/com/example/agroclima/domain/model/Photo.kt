package com.example.agroclima.domain.model

import java.time.Instant

data class Photo(
    val id: String,
    val url: String,
    val createdAt: Instant
)
