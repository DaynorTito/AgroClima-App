package com.example.agroclima.data.work

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.agroclima.AgroClimaApp
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.local.db.entity.PendingUploadEntity
import com.example.agroclima.domain.model.PhotoOwnerType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.IOException

class PhotoUploadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val ownerId = inputData.getString(KEY_OWNER_ID)
            ?.takeIf(String::isNotBlank) ?: return Result.failure()
        val ownerType = inputData.getString(KEY_OWNER_TYPE)
            ?.let { value -> PhotoOwnerType.entries.firstOrNull { it.name == value } }
            ?: return Result.failure()
        val container = (applicationContext as AgroClimaApp).appContainer
        val dao = container.database.pendingUploadDao()
        val uploads = dao.takePending(ownerType.name, ownerId, MAX_FILES_PER_REQUEST)
        if (uploads.isEmpty()) return Result.success()

        uploads.filter { it.attempts >= MAX_ATTEMPTS }.forEach {
            dao.updateStatus(
                it.id,
                FAILED,
                it.attempts,
                it.lastErrorCode ?: ERROR_MAX_ATTEMPTS
            )
        }
        val candidates = uploads.filter { it.attempts < MAX_ATTEMPTS }
        val available = candidates.filter { upload ->
            if (File(upload.filePath).isFile) {
                true
            } else {
                dao.updateStatus(
                    upload.id,
                    FAILED,
                    upload.attempts,
                    ERROR_FILE_MISSING
                )
                false
            }
        }
        if (available.isEmpty()) return Result.failure()

        val parts = available.map { upload ->
            MultipartBody.Part.createFormData(
                PART_NAME,
                File(upload.filePath).name,
                File(upload.filePath).asRequestBody(JPEG_MEDIA_TYPE)
            )
        }

        val response = try {
            when (ownerType) {
                PhotoOwnerType.CROP -> container.photoApi.uploadCropPhotos(ownerId, parts)
                PhotoOwnerType.PLANT -> container.photoApi.uploadPlantPhotos(ownerId, parts)
            }
        } catch (_: IOException) {
            return retryOrFail(dao, available, ERROR_NETWORK)
        }

        return when {
            response.code() == CREATED -> {
                available.forEach { upload ->
                    dao.deleteById(upload.id)
                    deleteFileSafely(upload.filePath)
                }
                refreshOwner(container, ownerType, ownerId)
                if (dao.countPending(ownerType.name, ownerId) > 0) {
                    container.photoUploadScheduler.enqueue(ownerType, ownerId)
                }
                Result.success()
            }
            response.code() == 401 -> Result.failure()
            response.code() == 403 || response.code() == 404 -> {
                available.forEach { upload ->
                    dao.deleteById(upload.id)
                    deleteFileSafely(upload.filePath)
                }
                Result.failure()
            }
            response.code() == 400 || response.code() == 413 || response.code() == 422 -> {
                val code = when (response.code()) {
                    400 -> ERROR_VALIDATION
                    413 -> ERROR_TOO_LARGE
                    else -> ERROR_LIMIT
                }
                available.forEach { upload ->
                    dao.updateStatus(upload.id, FAILED, upload.attempts + 1, code)
                }
                Result.failure()
            }
            response.code() >= 500 ->
                retryOrFail(dao, available, "HTTP_${response.code()}")
            else -> {
                available.forEach { upload ->
                    dao.updateStatus(upload.id, FAILED, upload.attempts + 1, "HTTP_${response.code()}")
                }
                Result.failure()
            }
        }
    }

    private suspend fun retryOrFail(
        dao: com.example.agroclima.data.local.db.dao.PendingUploadDao,
        uploads: List<PendingUploadEntity>,
        errorCode: String
    ): Result {
        var hasRetryable = false
        uploads.forEach { upload ->
            val attempts = upload.attempts + 1
            val status = if (attempts >= MAX_ATTEMPTS) FAILED else PENDING
            if (status == PENDING) hasRetryable = true
            dao.updateStatus(upload.id, status, attempts, errorCode)
        }
        return if (hasRetryable) Result.retry() else Result.failure()
    }

    private suspend fun refreshOwner(
        container: com.example.agroclima.di.AppContainer,
        ownerType: PhotoOwnerType,
        ownerId: String
    ) {
        val result = when (ownerType) {
            PhotoOwnerType.CROP -> container.cropRepository.refreshCrop(ownerId)
            PhotoOwnerType.PLANT -> container.plantManagementRepository.refreshPlant(ownerId)
        }
        if (result is AppResult.Failure) {
            Log.e(TAG, "Uploaded photos but the owner could not be refreshed.")
        }
    }

    private fun deleteFileSafely(path: String) {
        try {
            PhotoFileStore.delete(path)
        } catch (exception: IOException) {
            Log.e(TAG, "An uploaded photo file could not be removed from local storage.", exception)
        }
    }

    companion object {
        const val KEY_OWNER_TYPE = "owner_type"
        const val KEY_OWNER_ID = "owner_id"
        private const val MAX_FILES_PER_REQUEST = 5
        private const val MAX_ATTEMPTS = 5
        private const val PART_NAME = "photos"
        private const val CREATED = 201
        private const val PENDING = "PENDING"
        private const val FAILED = "FAILED"
        const val ERROR_NETWORK = "NETWORK"
        const val ERROR_TOO_LARGE = "PAYLOAD_TOO_LARGE"
        const val ERROR_LIMIT = "BUSINESS_RULE_VIOLATION"
        private const val ERROR_VALIDATION = "VALIDATION_ERROR"
        private const val ERROR_FILE_MISSING = "FILE_NOT_FOUND"
        private const val ERROR_MAX_ATTEMPTS = "MAX_ATTEMPTS"
        private val JPEG_MEDIA_TYPE = "image/jpeg".toMediaType()
        private const val TAG = "AgroClimaPhotoUpload"
    }
}
