package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.mapper.toDomain
import com.example.agroclima.data.remote.api.SpeciesApi

class SpeciesRepositoryImpl(
    private val speciesApi: SpeciesApi
) : SpeciesRepository {
    override suspend fun search(
        query: String,
        page: Int,
        limit: Int
    ): AppResult<SpeciesSearchPage> =
        safeApiCall {
            val response = speciesApi.searchSpecies(query, page, limit)
            SpeciesSearchPage(
                species = response.species.map { it.toDomain() },
                total = response.pagination.total,
                page = response.pagination.page,
                limit = response.pagination.limit
            )
        }
}
