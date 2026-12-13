package com.example.agroclima.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.agroclima.data.local.db.entity.ForecastCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ForecastCacheDao {
    @Query("SELECT * FROM forecast_cache WHERE scopeKey = :scopeKey")
    fun observe(scopeKey: String): Flow<ForecastCacheEntity?>

    @Query("SELECT * FROM forecast_cache WHERE scopeKey = :scopeKey")
    suspend fun get(scopeKey: String): ForecastCacheEntity?

    @Upsert
    suspend fun upsert(entry: ForecastCacheEntity)

    @Query("DELETE FROM forecast_cache WHERE scopeKey = :scopeKey")
    suspend fun delete(scopeKey: String)

    @Query("DELETE FROM forecast_cache")
    suspend fun deleteAll()
}
