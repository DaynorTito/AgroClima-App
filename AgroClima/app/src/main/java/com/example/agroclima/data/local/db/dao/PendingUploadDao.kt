package com.example.agroclima.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.agroclima.data.local.db.entity.PendingUploadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingUploadDao {
    @Query(
        "SELECT * FROM pending_uploads " +
            "WHERE ownerType = :ownerType AND ownerId = :ownerId " +
            "ORDER BY createdAt ASC"
    )
    fun observeOwner(ownerType: String, ownerId: String): Flow<List<PendingUploadEntity>>

    @Query(
        "SELECT COUNT(*) FROM pending_uploads " +
            "WHERE ownerType = :ownerType AND ownerId = :ownerId " +
            "AND status = 'PENDING'"
    )
    suspend fun countPending(ownerType: String, ownerId: String): Int

    @Query(
        "SELECT COUNT(*) FROM pending_uploads " +
            "WHERE ownerType = :ownerType AND ownerId = :ownerId"
    )
    suspend fun countUnuploaded(ownerType: String, ownerId: String): Int

    @Query(
        "SELECT * FROM pending_uploads " +
            "WHERE ownerType = :ownerType AND ownerId = :ownerId " +
            "AND status = 'PENDING' ORDER BY createdAt ASC LIMIT :limit"
    )
    suspend fun takePending(ownerType: String, ownerId: String, limit: Int): List<PendingUploadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(uploads: List<PendingUploadEntity>)

    @Query(
        "SELECT * FROM pending_uploads " +
            "WHERE id = :id LIMIT 1"
    )
    suspend fun findById(id: String): PendingUploadEntity?

    @Query(
        "UPDATE pending_uploads SET status = 'PENDING', attempts = 0, lastErrorCode = NULL " +
            "WHERE ownerType = :ownerType AND ownerId = :ownerId AND status = 'FAILED'"
    )
    suspend fun retryFailed(ownerType: String, ownerId: String)

    @Query("UPDATE pending_uploads SET status = :status, attempts = :attempts, lastErrorCode = :lastErrorCode WHERE id = :id")
    suspend fun updateStatus(
        id: String,
        status: String,
        attempts: Int,
        lastErrorCode: String?
    )

    @Query("DELETE FROM pending_uploads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pending_uploads")
    suspend fun deleteAll()

    @Query("DELETE FROM pending_uploads WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun deleteOwner(ownerType: String, ownerId: String)
}
