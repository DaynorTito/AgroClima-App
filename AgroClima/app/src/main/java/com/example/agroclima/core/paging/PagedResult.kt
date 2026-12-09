package com.example.agroclima.core.paging

import kotlinx.serialization.Serializable

@Serializable
data class PagedResult<T>(
    val items: List<T>,
    val pagination: Pagination
)
