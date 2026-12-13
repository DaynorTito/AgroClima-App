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
import retrofit2.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PhotoRepositoryImplTest {
    @Test
    fun enqueueUploadsCreatesPendingRowsWithOwnerAndFiles() = runBlocking {
        val dao = FakePendingUploadDao()
        val scheduled = mutableListOf<Pair<PhotoOwnerType, String>>()
        val repository = PhotoRepositoryImpl(
            FakePhotoApi(),
            dao,
            { ownerType, ownerId -> scheduled += ownerType to ownerId },
            { 123L }
        )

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
        assertEquals(listOf(PhotoOwnerType.CROP to "crop-1"), scheduled)
    }

    @Test
    fun deleteUploadedPhotoUsesOwnerEndpoint() = runBlocking {
        val api = FakePhotoApi()
        val repository = PhotoRepositoryImpl(api, FakePendingUploadDao(), { _, _ -> })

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

    @Test
    fun retryFailedResetsRowsAndSchedulesOwnerWork() = runBlocking {
        val dao = FakePendingUploadDao().apply {
            rows += pendingUpload(status = "FAILED", attempts = 4)
        }
        val scheduled = mutableListOf<Pair<PhotoOwnerType, String>>()
        val repository = PhotoRepositoryImpl(
            FakePhotoApi(),
            dao,
            { ownerType, ownerId -> scheduled += ownerType to ownerId }
        )

        repository.retryFailed(PhotoOwnerType.PLANT, "plant-1")

        assertEquals("PENDING", dao.rows.single().status)
        assertEquals(0, dao.rows.single().attempts)
        assertEquals(null, dao.rows.single().lastErrorCode)
        assertEquals(listOf(PhotoOwnerType.PLANT to "plant-1"), scheduled)
    }

    @Test
    fun countUnuploadedIncludesFailedRows() = runBlocking {
        val dao = FakePendingUploadDao().apply {
            rows += pendingUpload(status = "PENDING")
            rows += pendingUpload(id = "upload-2", status = "FAILED")
        }
        val repository = PhotoRepositoryImpl(FakePhotoApi(), dao, { _, _ -> })

        assertEquals(2, repository.countUnuploaded(PhotoOwnerType.PLANT, "plant-1"))
    }

    @Test
    fun removePendingDeletesOnlyLocalRowAndFile() = runBlocking {
        val directory = File.createTempFile("photo-test-", "").apply {
            delete()
            resolve("files/pending_photos").mkdirs()
        }.resolve("files/pending_photos")
        val file = File(directory, "pending.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val dao = FakePendingUploadDao().apply {
            rows += pendingUpload().copy(filePath = file.absolutePath)
        }
        val api = FakePhotoApi()
        val repository = PhotoRepositoryImpl(api, dao, { _, _ -> })

        repository.removePending("upload-1")

        assertTrue(dao.rows.isEmpty())
        assertTrue(!file.exists())
        assertEquals(null, api.deletedCrop)
        assertEquals(null, api.deletedPlant)
        directory.parentFile?.parentFile?.deleteRecursively()
        Unit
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

        override suspend fun countUnuploaded(ownerType: String, ownerId: String): Int =
            rows.count { it.ownerType == ownerType && it.ownerId == ownerId }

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

        override suspend fun findById(id: String): PendingUploadEntity? =
            rows.firstOrNull { it.id == id }

        override suspend fun retryFailed(ownerType: String, ownerId: String) {
            rows.indices.forEach { index ->
                val upload = rows[index]
                if (upload.ownerType == ownerType &&
                    upload.ownerId == ownerId &&
                    upload.status == "FAILED"
                ) {
                    rows[index] = upload.copy(
                        status = "PENDING",
                        attempts = 0,
                        lastErrorCode = null
                    )
                }
            }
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
        ): Response<PhotoEnvelopeDto> = Response.success(PhotoEnvelopeDto(emptyList()))

        override suspend fun deletePlantPhoto(
            plantId: String,
            photoId: String
        ) {
            deletedPlant = "$plantId/$photoId"
        }

        override suspend fun uploadCropPhotos(
            cropId: String,
            photos: List<MultipartBody.Part>
        ): Response<PhotoEnvelopeDto> = Response.success(PhotoEnvelopeDto(emptyList()))

        override suspend fun deleteCropPhoto(
            cropId: String,
            photoId: String
        ) {
            deletedCrop = "$cropId/$photoId"
        }

    }

    private companion object {
        fun pendingUpload(
            id: String = "upload-1",
            status: String = "PENDING",
            attempts: Int = 0
        ) = PendingUploadEntity(
            id = id,
            ownerType = PhotoOwnerType.PLANT.name,
            ownerId = "plant-1",
            filePath = "/tmp/$id.jpg",
            status = status,
            attempts = attempts,
            lastErrorCode = "previous",
            createdAt = 123L
        )
    }
}
