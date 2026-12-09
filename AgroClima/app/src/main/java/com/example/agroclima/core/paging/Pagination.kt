package com.example.agroclima.core.paging

import kotlinx.serialization.Serializable

@Serializable
data class Pagination(
    val page: Int,
    val limit: Int,
    val total: Int
)
