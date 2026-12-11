package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.local.db.dao.PendingUploadDao
import com.example.agroclima.data.local.db.entity.PendingUploadEntity
import com.example.agroclima.data.remote.api.PhotoApi
import com.example.agroclima.data.remote.dto.PhotoEnvelopeDto
import com.example.agroclima.domain.model.PhotoOwnerType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.MultipartBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PhotoRepositoryImplTest {
    @Test
    fun enqueueUploadsCreatesPendingRowsWithOwnerAndFiles() = runBlocking {
        val dao = FakePendingUploadDao()
        val repository = PhotoRepositoryImpl(
            FakePhotoApi(),
            dao
        ) { 123L }

        val uploads = repository.enqueueUploads(
            PhotoOwnerType.CROP,
            "crop-1",
            listOf(File("/tmp/one.jpg"), File("/tmp/two.jpg"))
        )

        assertEquals(2, uploads.size)
        assertEquals(2, dao.rows.size)
        assertEquals("CROP", dao.rows[0].ownerType)
        assertEquals("crop-1", dao.rows[0].ownerId)
        assertEquals("PENDING", dao.rows[0].status)
        assertTrue(dao.rows[0].filePath.endsWith("one.jpg"))
        assertEquals(123L, dao.rows[0].createdAt)
        assertEquals(2, repository.countPending(PhotoOwnerType.CROP, "crop-1"))
    }

    @Test
    fun deleteUploadedPhotoUsesOwnerEndpoint() = runBlocking {
        val api = FakePhotoApi()
        val repository = PhotoRepositoryImpl(api, FakePendingUploadDao())

        val cropResult = repository.deleteUploadedPhoto(
            PhotoOwnerType.CROP,
            "crop-1",
            "photo-1"
        )
        val plantResult = repository.deleteUploadedPhoto(
            PhotoOwnerType.PLANT,
            "plant-1",
            "photo-2"
        )

        assertTrue(cropResult is AppResult.Success)
        assertTrue(plantResult is AppResult.Success)
        assertEquals("crop-1/photo-1", api.deletedCrop)
        assertEquals("plant-1/photo-2", api.deletedPlant)
    }

    private class FakePendingUploadDao : PendingUploadDao {
        val rows = mutableListOf<PendingUploadEntity>()
        private val state = MutableStateFlow(rows.toList())

        override fun observeOwner(
            ownerType: String,
            ownerId: String
        ): Flow<List<PendingUploadEntity>> =
            state.map { uploads ->
                uploads.filter {
                    it.ownerType == ownerType && it.ownerId == ownerId
                }
            }

        override suspend fun countPending(ownerType: String, ownerId: String): Int =
            rows.count {
                it.ownerType == ownerType &&
                    it.ownerId == ownerId &&
                    it.status == "PENDING"
            }

        override suspend fun takePending(
            ownerType: String,
            ownerId: String,
            limit: Int
        ): List<PendingUploadEntity> =
            rows.filter {
                it.ownerType == ownerType &&
                    it.ownerId == ownerId &&
                    it.status == "PENDING"
            }.take(limit)

        override suspend fun insertAll(uploads: List<PendingUploadEntity>) {
            rows.addAll(uploads)
            state.value = rows.toList()
        }

        override suspend fun updateStatus(
            id: String,
            status: String,
            attempts: Int,
            lastErrorCode: String?
        ) {
            val index = rows.indexOfFirst { it.id == id }
            if (index >= 0) {
                rows[index] = rows[index].copy(
                    status = status,
                    attempts = attempts,
                    lastErrorCode = lastErrorCode
                )
                state.value = rows.toList()
            }
        }

        override suspend fun deleteById(id: String) {
            rows.removeAll { it.id == id }
            state.value = rows.toList()
        }

        override suspend fun deleteAll() {
            rows.clear()
            state.value = emptyList()
        }

        override suspend fun deleteOwner(ownerType: String, ownerId: String) {
            rows.removeAll {
                it.ownerType == ownerType && it.ownerId == ownerId
            }
            state.value = rows.toList()
        }
    }

    private class FakePhotoApi : PhotoApi {
        var deletedCrop: String? = null
        var deletedPlant: String? = null

        override suspend fun uploadPlantPhotos(
            plantId: String,
            photos: List<MultipartBody.Part>
        ): PhotoEnvelopeDto = PhotoEnvelopeDto(emptyList())

        override suspend fun deletePlantPhoto(
            plantId: String,
            photoId: String
        ) {
            deletedPlant = "$plantId/$photoId"
        }

        override suspend fun uploadCropPhotos(
            cropId: String,
            photos: List<MultipartBody.Part>
        ): PhotoEnvelopeDto = PhotoEnvelopeDto(emptyList())

        override suspend fun deleteCropPhoto(
            cropId: String,
            photoId: String
        ) {
            deletedCrop = "$cropId/$photoId"
        }
    }
}
