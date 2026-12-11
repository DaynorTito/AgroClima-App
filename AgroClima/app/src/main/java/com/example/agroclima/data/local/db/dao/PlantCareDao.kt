package com.example.agroclima.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.agroclima.data.local.db.entity.PlantCareEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlantCareDao {
    @Query("SELECT * FROM plant_care WHERE plantId = :plantId")
    fun observeCare(plantId: String): Flow<PlantCareEntity?>

    @Upsert
    suspend fun upsert(care: PlantCareEntity)

    @Query("DELETE FROM plant_care WHERE plantId = :plantId")
    suspend fun deleteByPlantId(plantId: String)

    @Query("DELETE FROM plant_care")
    suspend fun deleteAll()
}
