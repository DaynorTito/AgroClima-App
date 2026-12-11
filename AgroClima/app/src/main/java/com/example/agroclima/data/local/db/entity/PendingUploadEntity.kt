package com.example.agroclima.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pending_uploads",
    indices = [Index("ownerType"), Index("ownerId"), Index("status")]
)
data class PendingUploadEntity(
    @PrimaryKey val id: String,
    val ownerType: String,
    val ownerId: String,
    val filePath: String,
    val status: String,
    val attempts: Int,
    val lastErrorCode: String?,
    val createdAt: Long
)
