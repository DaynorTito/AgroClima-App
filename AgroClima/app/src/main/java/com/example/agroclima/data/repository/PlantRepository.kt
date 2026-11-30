package com.example.agroclima.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.agroclima.data.local.AgroClimaDatabase
import com.example.agroclima.data.local.toDomain
import com.example.agroclima.data.local.toEntity
import com.example.agroclima.domain.model.Crop
import com.example.agroclima.domain.model.Plant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlantRepository(
    private val database: AgroClimaDatabase,
    context: Context
) {
    private val preferences = context.applicationContext
        .getSharedPreferences("agroclima_local_data", Context.MODE_PRIVATE)

    fun observePlants(): Flow<List<Plant>> = database.plantDao()
        .observeAllWithCrop()
        .map { plants -> plants.map { it.plant.toDomain() } }

    fun observePlantById(plantId: String): Flow<Plant?> = database.plantDao()
        .observeById(plantId)
        .map { it?.toDomain() }

    fun observeCrops(): Flow<List<Crop>> = database.cropDao()
        .observeAll()
        .map { crops -> crops.map { it.toDomain() } }

    suspend fun savePlant(plant: Plant) = database.plantDao().upsert(plant.toEntity())

    suspend fun deletePlant(plantId: String) = database.plantDao().deleteById(plantId)

    suspend fun saveCrop(crop: Crop) = database.cropDao().upsert(crop.toEntity())

    suspend fun deleteCrop(cropId: String) = database.cropDao().deleteById(cropId)

    suspend fun seedDemoDataIfNeeded(crops: List<Crop>, plants: List<Plant>) {
        if (preferences.getBoolean(DEMO_DATA_INITIALIZED, false)) return

        database.withTransaction {
            if (database.cropDao().count() == 0) {
                database.cropDao().upsertAll(crops.map(Crop::toEntity))
            }
            if (database.plantDao().count() == 0) {
                database.plantDao().upsertAll(plants.map(Plant::toEntity))
            }
        }
        preferences.edit().putBoolean(DEMO_DATA_INITIALIZED, true).apply()
    }

    private companion object {
        const val DEMO_DATA_INITIALIZED = "demo_data_initialized"
    }
}