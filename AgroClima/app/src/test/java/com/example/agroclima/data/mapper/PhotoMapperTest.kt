package com.example.agroclima.data.mapper

import com.example.agroclima.data.local.db.entity.PendingUploadEntity
import com.example.agroclima.data.remote.dto.PhotoDto
import com.example.agroclima.domain.model.PendingUploadStatus
import com.example.agroclima.domain.model.PhotoOwnerType
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoMapperTest {
    @Test
    fun photoDtoMapsToDomainInstant() {
        val photo = PhotoDto(
            id = "photo-1",
            url = "https://example.invalid/photo.jpg",
            createdAt = "2026-12-09T12:00:00Z"
        ).toDomain()

        assertEquals("photo-1", photo.id)
        assertEquals("2026-12-09T12:00:00Z", photo.createdAt.toString())
    }

    @Test
    fun pendingUploadEntityMapsEnums() {
        val upload = PendingUploadEntity(
            id = "upload-1",
            ownerType = "CROP",
            ownerId = "crop-1",
            filePath = "/data/photo.jpg",
            status = "PENDING",
            attempts = 0,
            lastErrorCode = null,
            createdAt = 123L
        ).toDomain()

        assertEquals(PhotoOwnerType.CROP, upload.ownerType)
        assertEquals(PendingUploadStatus.PENDING, upload.status)
        assertEquals("/data/photo.jpg", upload.filePath)
    }
}
