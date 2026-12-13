package com.example.agroclima.data.work

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.agroclima.domain.model.PhotoOwnerType
import java.util.concurrent.TimeUnit

class PhotoUploadScheduler(
    private val workManager: WorkManager
) {
    fun enqueue(ownerType: PhotoOwnerType, ownerId: String) {
        val request = OneTimeWorkRequestBuilder<PhotoUploadWorker>()
            .setInputData(
                workDataOf(
                    PhotoUploadWorker.KEY_OWNER_TYPE to ownerType.name,
                    PhotoUploadWorker.KEY_OWNER_ID to ownerId
                )
            )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                INITIAL_BACKOFF_SECONDS,
                TimeUnit.SECONDS
            )
            .addTag(PHOTO_UPLOAD_TAG)
            .build()
        workManager.enqueueUniqueWork(
            uniqueWorkName(ownerType, ownerId),
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }

    fun uniqueWorkName(ownerType: PhotoOwnerType, ownerId: String): String =
        "photo-upload-${ownerType.name.lowercase()}-$ownerId"

    companion object {
        const val PHOTO_UPLOAD_TAG = "photo-upload"
        private const val INITIAL_BACKOFF_SECONDS = 30L
    }
}
