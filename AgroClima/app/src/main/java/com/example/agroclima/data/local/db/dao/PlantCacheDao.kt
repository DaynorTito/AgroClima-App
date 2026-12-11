package com.example.agroclima.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.agroclima.data.local.db.entity.PlantCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlantCacheDao {
    @Query("SELECT * FROM plant_cache WHERE cropId = :cropId ORDER BY name COLLATE NOCASE ASC")
    fun observeByCrop(cropId: String): Flow<List<PlantCacheEntity>>

    @Query("SELECT * FROM plant_cache WHERE id = :plantId")
    fun observeById(plantId: String): Flow<PlantCacheEntity?>

    @Upsert
    suspend fun upsertAll(plants: List<PlantCacheEntity>)

    @Upsert
    suspend fun upsert(plant: PlantCacheEntity)

    @Query("DELETE FROM plant_cache WHERE cropId = :cropId")
    suspend fun deleteByCrop(cropId: String)

    @Query("DELETE FROM plant_cache WHERE id = :plantId")
    suspend fun deleteById(plantId: String)

    @Query("DELETE FROM plant_cache")
    suspend fun deleteAll()
}
