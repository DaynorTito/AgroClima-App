package com.example.agroclima.data.work

import java.io.File
import java.io.IOException

object PhotoFileStore {
    fun delete(path: String) {
        val file = File(path).canonicalFile
        if (!file.isWithinPendingPhotos()) {
            throw IOException("Photo file is outside the pending photo directory.")
        }
        if (file.exists() && !file.delete()) {
            throw IOException("A pending photo could not be deleted.")
        }
    }

    fun deletePendingDirectory(filesDirectory: File) {
        val directory = File(filesDirectory, PENDING_DIRECTORY)
        if (directory.exists() && !directory.deleteRecursively()) {
            throw IOException("Pending photo files could not be deleted.")
        }
    }

    fun createPendingDirectory(filesDirectory: File): File {
        val directory = File(filesDirectory, PENDING_DIRECTORY)
        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Pending photo storage could not be created.")
        }
        return directory
    }

    private fun File.isWithinPendingPhotos(): Boolean {
        val directory = parentFile
        return directory?.name == PENDING_DIRECTORY &&
            directory.parentFile?.name == "files"
    }

    private const val PENDING_DIRECTORY = "pending_photos"
}
