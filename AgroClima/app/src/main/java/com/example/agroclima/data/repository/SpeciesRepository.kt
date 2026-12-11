package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.domain.model.SpeciesSummary

interface SpeciesRepository {
    suspend fun search(query: String, page: Int, limit: Int): AppResult<SpeciesSearchPage>
}

data class SpeciesSearchPage(
    val species: List<SpeciesSummary>,
    val total: Int,
    val page: Int,
    val limit: Int
)
