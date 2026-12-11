package com.example.agroclima.data.remote.api

import com.example.agroclima.data.remote.dto.PlantCareEnvelopeDto
import com.example.agroclima.data.remote.dto.SpeciesSearchEnvelopeDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface SpeciesApi {
    @GET("species/search")
    suspend fun searchSpecies(
        @Query("q") q: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int
    ): SpeciesSearchEnvelopeDto

    @GET("plants/{plantId}/care")
    suspend fun getPlantCare(
        @Path("plantId") plantId: String
    ): PlantCareEnvelopeDto
}
