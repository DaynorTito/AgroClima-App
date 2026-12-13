package com.example.agroclima.data.work

import android.content.Context
import androidx.work.WorkManager
import com.example.agroclima.data.local.db.dao.PendingUploadDao
import com.example.agroclima.data.session.LocalDataCleaner

class PhotoDataCleaner(
    context: Context,
    private val pendingUploadDao: PendingUploadDao,
    private val workManager: WorkManager
) : LocalDataCleaner {
    private val filesDirectory = context.applicationContext.filesDir

    override suspend fun clear() {
        workManager.cancelAllWorkByTag(PhotoUploadScheduler.PHOTO_UPLOAD_TAG)
        PhotoFileStore.deletePendingDirectory(filesDirectory)
        pendingUploadDao.deleteAll()
    }
}
