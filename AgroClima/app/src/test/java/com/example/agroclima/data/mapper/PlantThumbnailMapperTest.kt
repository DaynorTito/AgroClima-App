package com.example.agroclima.data.mapper

import com.example.agroclima.data.remote.dto.PlantDto
import com.example.agroclima.data.remote.dto.PlantPhotoDto
import org.junit.Assert.assertEquals
import org.junit.Test

class PlantThumbnailMapperTest {
    @Test
    fun listThumbnailSurvivesCacheMappingWithoutDroppingDetailPhotos() {
        val dto = plantDto(
            thumbnailUrl = "https://images.example/thumbnail.jpg",
            photos = listOf(
                PlantPhotoDto(
                    id = "photo-1",
                    url = "https://images.example/full.jpg",
                    createdAt = "2026-12-10T12:00:00Z"
                )
            )
        )

        val cached = dto.toEntity(fetchedAt = 1L)
        val plant = cached.toDomain()

        assertEquals("https://images.example/thumbnail.jpg", plant.thumbnailUrl)
        assertEquals("https://images.example/full.jpg", plant.photos.single().url)
    }

    @Test
    fun plantDetailsUseFirstPhotoAsThumbnailWhenNoThumbnailFieldIsReturned() {
        val dto = plantDto(
            photos = listOf(
                PlantPhotoDto(
                    id = "photo-1",
                    url = "https://images.example/first.jpg",
                    createdAt = "2026-12-10T12:00:00Z"
                ),
                PlantPhotoDto(
                    id = "photo-2",
                    url = "https://images.example/second.jpg",
                    createdAt = "2026-12-11T12:00:00Z"
                )
            )
        )

        assertEquals(
            "https://images.example/first.jpg",
            dto.toEntity(fetchedAt = 1L).toDomain().thumbnailUrl
        )
    }

    private fun plantDto(
        thumbnailUrl: String? = null,
        photos: List<PlantPhotoDto> = emptyList()
    ) = PlantDto(
        id = "plant-1",
        cropId = "crop-1",
        name = "Tomato",
        type = "Herbal",
        locationLatitude = 1.0,
        locationLongitude = 2.0,
        health = "Healthy",
        thumbnailUrl = thumbnailUrl,
        photos = photos,
        createdAt = "2026-12-10T12:00:00Z",
        lastUpdated = "2026-12-10T12:00:00Z"
    )
}
