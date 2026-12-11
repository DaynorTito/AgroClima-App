package com.example.agroclima.domain.model

enum class PhotoOwnerType {
    CROP,
    PLANT
}

enum class PendingUploadStatus {
    PENDING,
    FAILED
}

data class PendingUpload(
    val id: String,
    val ownerType: PhotoOwnerType,
    val ownerId: String,
    val filePath: String,
    val status: PendingUploadStatus,
    val attempts: Int,
    val lastErrorCode: String?,
    val createdAt: Long
)
