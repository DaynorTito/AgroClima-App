package com.example.agroclima.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ErrorEnvelopeDto(
    val message: String? = null,
    val error: ApiErrorDto? = null
)

@Serializable
data class ApiErrorDto(
    val code: String? = null,
    val details: List<FieldIssueDto> = emptyList()
)

@Serializable
data class FieldIssueDto(
    val field: String,
    val issue: String
)
