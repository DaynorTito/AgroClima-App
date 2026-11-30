package com.example.agroclima

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.agroclima.data.local.AgroClimaDatabase
import com.example.agroclima.data.local.CropEntity
import com.example.agroclima.data.local.PlantEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AgroClimaDatabaseTest {
    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun plantCropCrudMaintainsRelationAndNullsCropOnCropDeletion() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            context,
            AgroClimaDatabase::class.java
        ).build()

        try {
            database.cropDao().upsert(sampleCrop)
            database.plantDao().upsert(samplePlant)

            val initialPlant = database.plantDao().observeAllWithCrop().first().single()
            assertEquals(sampleCrop.id, initialPlant.crop?.id)

            database.plantDao().upsert(samplePlant.copy(name = "Updated plant"))
            assertEquals(
                "Updated plant",
                database.plantDao().observeById(samplePlant.id).first()?.name
            )

            database.cropDao().deleteById(sampleCrop.id)
            assertNull(database.plantDao().observeAllWithCrop().first().single().crop)

            database.plantDao().deleteById(samplePlant.id)
            assertEquals(0, database.plantDao().count())
        } finally {
            database.close()
        }
    }

    @Test
    fun recordsSurviveClosingAndReopeningDatabase() = runBlocking {
        val databaseName = "agroclima-persistence-test.db"
        context.deleteDatabase(databaseName)

        val firstOpen = Room.databaseBuilder(
            context,
            AgroClimaDatabase::class.java,
            databaseName
        ).build()
        firstOpen.cropDao().upsert(sampleCrop)
        firstOpen.plantDao().upsert(samplePlant)
        firstOpen.close()

        val reopened = Room.databaseBuilder(
            context,
            AgroClimaDatabase::class.java,
            databaseName
        ).build()
        try {
            assertEquals(samplePlant, reopened.plantDao().observeById(samplePlant.id).first())
            assertEquals(1, reopened.cropDao().count())
        } finally {
            reopened.close()
            context.deleteDatabase(databaseName)
        }
    }

    private companion object {
        val sampleCrop = CropEntity(
            id = "crop-test",
            name = "Test crop",
            description = "Local test crop",
            ownerId = "test-user",
            locationLatitude = -17.39,
            locationLongitude = -66.16,
            health = "Healthy"
        )

        val samplePlant = PlantEntity(
            id = "plant-test",
            name = "Test plant",
            description = "Local test plant",
            type = "Grain",
            age = 3,
            locationLatitude = -17.39,
            locationLongitude = -66.16,
            health = "Healthy",
            cropId = sampleCrop.id,
            speciesId = null,
            createdBy = "test-user"
        )
    }
}