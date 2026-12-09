package com.example.agroclima.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CropDao {
    @Query("SELECT * FROM crops ORDER BY name")
    fun observeAll(): Flow<List<CropEntity>>

    @Query("SELECT * FROM crops WHERE id = :cropId")
    fun observeById(cropId: String): Flow<CropEntity?>

    @Query("SELECT COUNT(*) FROM crops")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(crop: CropEntity)

    @Upsert
    suspend fun upsertAll(crops: List<CropEntity>)

    @Query("DELETE FROM crops WHERE id = :cropId")
    suspend fun deleteById(cropId: String)
}

@Dao
interface PlantDao {
    @Transaction
    @Query("SELECT * FROM plants ORDER BY name")
    fun observeAllWithCrop(): Flow<List<PlantWithCrop>>

    @Query("SELECT * FROM plants WHERE id = :plantId")
    fun observeById(plantId: String): Flow<PlantEntity?>

    @Query("SELECT COUNT(*) FROM plants")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(plant: PlantEntity)

    @Upsert
    suspend fun upsertAll(plants: List<PlantEntity>)

    @Query("DELETE FROM plants WHERE id = :plantId")
    suspend fun deleteById(plantId: String)

    @Query("DELETE FROM plants WHERE cropId = :cropId")
    suspend fun deleteByCropId(cropId: String)
}