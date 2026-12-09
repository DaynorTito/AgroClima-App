package com.example.agroclima.domain.model

import java.time.Instant

data class CropSummary(
    val id: String,
    val name: String,
    val health: Health,
    val plantCount: Int,
    val role: CropRole,
    val createdAt: Instant,
    val lastUpdated: Instant,
    val thumbnailUrl: String?
)

enum class CropRole(val apiValue: String) {
    OWNER("owner"),
    MEMBER("member");

    companion object {
        fun fromApi(value: String): CropRole =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unsupported crop role: $value")
    }
}

enum class CropSort(val apiValue: String) {
    LAST_UPDATED("-lastUpdated"),
    NAME_A_TO_Z("name"),
    NAME_Z_TO_A("-name"),
    NEWEST("-createdAt"),
    OLDEST("createdAt")
}

data class CropFilter(
    val query: String? = null,
    val health: Health? = null,
    val sort: CropSort = CropSort.LAST_UPDATED
)

data class CropDraft(
    val id: String,
    val name: String,
    val description: String?,
    val latitude: Double?,
    val longitude: Double?,
    val updatedAt: Instant
)

data class CropPage(
    val page: Int,
    val limit: Int,
    val total: Int
)
