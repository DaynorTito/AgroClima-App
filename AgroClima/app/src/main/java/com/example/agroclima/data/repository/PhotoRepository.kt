package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.domain.model.PendingUpload
import com.example.agroclima.domain.model.Photo
import com.example.agroclima.domain.model.PhotoOwnerType
import kotlinx.coroutines.flow.Flow
import java.io.File

interface PhotoRepository {
    fun observePending(ownerType: PhotoOwnerType, ownerId: String): Flow<List<PendingUpload>>
    suspend fun countPending(ownerType: PhotoOwnerType, ownerId: String): Int
    suspend fun countUnuploaded(ownerType: PhotoOwnerType, ownerId: String): Int
    suspend fun enqueueUploads(
        ownerType: PhotoOwnerType,
        ownerId: String,
        files: List<File>
    ): List<PendingUpload>
    suspend fun removePending(uploadId: String)
    suspend fun retryFailed(ownerType: PhotoOwnerType, ownerId: String)
    suspend fun deleteUploadedPhoto(
        ownerType: PhotoOwnerType,
        ownerId: String,
        photoId: String
    ): AppResult<Unit>
}
