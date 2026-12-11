package com.example.agroclima.data.mapper

import com.example.agroclima.data.local.db.entity.PendingUploadEntity
import com.example.agroclima.data.remote.dto.PhotoDto
import com.example.agroclima.domain.model.PendingUpload
import com.example.agroclima.domain.model.PendingUploadStatus
import com.example.agroclima.domain.model.Photo
import com.example.agroclima.domain.model.PhotoOwnerType
import java.time.Instant

fun PhotoDto.toDomain(): Photo =
    Photo(
        id = id,
        url = url,
        createdAt = Instant.parse(createdAt)
    )

fun PendingUploadEntity.toDomain(): PendingUpload =
    PendingUpload(
        id = id,
        ownerType = PhotoOwnerType.valueOf(ownerType),
        ownerId = ownerId,
        filePath = filePath,
        status = PendingUploadStatus.valueOf(status),
        attempts = attempts,
        lastErrorCode = lastErrorCode,
        createdAt = createdAt
    )
