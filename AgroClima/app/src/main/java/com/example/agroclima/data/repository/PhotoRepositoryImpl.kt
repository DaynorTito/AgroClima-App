package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.local.db.dao.PendingUploadDao
import com.example.agroclima.data.local.db.entity.PendingUploadEntity
import com.example.agroclima.data.mapper.toDomain
import com.example.agroclima.data.remote.api.PhotoApi
import com.example.agroclima.data.work.PhotoFileStore
import com.example.agroclima.domain.model.PendingUpload
import com.example.agroclima.domain.model.PendingUploadStatus
import com.example.agroclima.domain.model.PhotoOwnerType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.UUID

class PhotoRepositoryImpl(
    private val photoApi: PhotoApi,
    private val pendingUploadDao: PendingUploadDao,
    private val scheduleUpload: (PhotoOwnerType, String) -> Unit,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis
) : PhotoRepository {
    override fun observePending(
        ownerType: PhotoOwnerType,
        ownerId: String
    ): Flow<List<PendingUpload>> =
        pendingUploadDao.observeOwner(ownerType.name, ownerId)
            .map { rows -> rows.map(PendingUploadEntity::toDomain) }

    override suspend fun countPending(
        ownerType: PhotoOwnerType,
        ownerId: String
    ): Int =
        pendingUploadDao.countPending(ownerType.name, ownerId)

    override suspend fun countUnuploaded(
        ownerType: PhotoOwnerType,
        ownerId: String
    ): Int =
        pendingUploadDao.countUnuploaded(ownerType.name, ownerId)

    override suspend fun enqueueUploads(
        ownerType: PhotoOwnerType,
        ownerId: String,
        files: List<File>
    ): List<PendingUpload> {
        val createdAt = currentTimeMillis()
        val uploads = files.mapIndexed { index, file ->
            PendingUploadEntity(
                id = UUID.randomUUID().toString(),
                ownerType = ownerType.name,
                ownerId = ownerId,
                filePath = file.absolutePath,
                status = PendingUploadStatus.PENDING.name,
                attempts = 0,
                lastErrorCode = null,
                createdAt = createdAt + index
            )
        }
        pendingUploadDao.insertAll(uploads)
        if (uploads.isNotEmpty()) scheduleUpload(ownerType, ownerId)
        return uploads.map(PendingUploadEntity::toDomain)
    }

    override suspend fun removePending(uploadId: String) {
        val upload = pendingUploadDao.findById(uploadId) ?: return
        PhotoFileStore.delete(upload.filePath)
        pendingUploadDao.deleteById(uploadId)
    }

    override suspend fun retryFailed(ownerType: PhotoOwnerType, ownerId: String) {
        pendingUploadDao.retryFailed(ownerType.name, ownerId)
        scheduleUpload(ownerType, ownerId)
    }

    override suspend fun deleteUploadedPhoto(
        ownerType: PhotoOwnerType,
        ownerId: String,
        photoId: String
    ): AppResult<Unit> =
        safeApiCall {
            when (ownerType) {
                PhotoOwnerType.CROP ->
                    photoApi.deleteCropPhoto(ownerId, photoId)
                PhotoOwnerType.PLANT ->
                    photoApi.deletePlantPhoto(ownerId, photoId)
            }
        }
}
