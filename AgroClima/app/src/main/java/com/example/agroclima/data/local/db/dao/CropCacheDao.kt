package com.example.agroclima.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.agroclima.data.local.db.entity.CropCacheEntity
import com.example.agroclima.data.local.db.entity.CropDraftEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CropCacheDao {
    @Query(
        """
        SELECT * FROM crop_cache
        WHERE (:query IS NULL OR name LIKE '%' || :query || '%')
        AND (:health IS NULL OR health = :health)
        ORDER BY
            CASE WHEN :sort = 'name' THEN name END COLLATE NOCASE ASC,
            CASE WHEN :sort = '-name' THEN name END COLLATE NOCASE DESC,
            CASE WHEN :sort = 'createdAt' THEN createdAt END ASC,
            CASE WHEN :sort = '-createdAt' THEN createdAt END DESC,
            CASE WHEN :sort = 'lastUpdated' THEN lastUpdated END ASC,
            CASE WHEN :sort = '-lastUpdated' THEN lastUpdated END DESC
        """
    )
    fun observeCrops(query: String?, health: String?, sort: String): Flow<List<CropCacheEntity>>

    @Query("SELECT * FROM crop_cache WHERE id = :id")
    fun observeById(id: String): Flow<CropCacheEntity?>

    @Query("SELECT * FROM crop_cache WHERE id = :id")
    fun observeDetailById(id: String): Flow<CropCacheEntity?>

    @Query("SELECT * FROM crop_cache WHERE id = :id")
    suspend fun getById(id: String): CropCacheEntity?

    @Query("SELECT * FROM crop_cache ORDER BY lastUpdated DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<CropCacheEntity>>

    @Query("SELECT COUNT(*) FROM crop_cache")
    suspend fun count(): Int

    @Query("SELECT id FROM crop_cache")
    suspend fun getAllIds(): List<String>

    @Query(
        "UPDATE crop_cache SET locationLatitude = :latitude, " +
            "locationLongitude = :longitude, fetchedAt = :fetchedAt WHERE id = :id"
    )
    suspend fun updateLocation(id: String, latitude: Double, longitude: Double, fetchedAt: Long)

    @Upsert
    suspend fun upsert(crop: CropCacheEntity)

    @Upsert
    suspend fun upsertAll(crops: List<CropCacheEntity>)

    @Query("DELETE FROM crop_cache")
    suspend fun deleteAll()

    @Query("DELETE FROM crop_cache WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM crop_cache WHERE id NOT IN (:ids)")
    suspend fun deleteExcept(ids: List<String>)
}

@Dao
interface CropDraftDao {
    @Query("SELECT * FROM crop_drafts ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CropDraftEntity>>

    @Upsert
    suspend fun upsert(draft: CropDraftEntity)

    @Query("DELETE FROM crop_drafts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM crop_drafts")
    suspend fun deleteAll()
}
