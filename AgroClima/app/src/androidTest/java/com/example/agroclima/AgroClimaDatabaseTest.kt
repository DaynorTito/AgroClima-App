package com.example.agroclima

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.agroclima.data.local.AgroClimaDatabase
import com.example.agroclima.data.local.CropEntity
import com.example.agroclima.data.local.PlantEntity
import com.example.agroclima.data.local.db.entity.CropCacheEntity
import com.example.agroclima.data.local.db.entity.CropDraftEntity
import com.example.agroclima.data.local.db.entity.UserEntity
import com.example.agroclima.data.local.db.entity.PendingUploadEntity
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
    fun pendingUploadsPersistAndObserveByOwner() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            context,
            AgroClimaDatabase::class.java
        ).build()

        try {
            database.pendingUploadDao().insertAll(
                listOf(
                    PendingUploadEntity(
                        id = "upload-1",
                        ownerType = "CROP",
                        ownerId = "crop-1",
                        filePath = "/data/pending/photo.jpg",
                        status = "PENDING",
                        attempts = 0,
                        lastErrorCode = null,
                        createdAt = 1L
                    )
                )
            )

            val uploads = database.pendingUploadDao()
                .observeOwner("CROP", "crop-1")
                .first()
            assertEquals(1, uploads.size)
            assertEquals("upload-1", uploads.single().id)
            assertEquals(1, database.pendingUploadDao().countPending("CROP", "crop-1"))
        } finally {
            database.close()
        }
    }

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

    @Test
    fun cropCacheSortsByCreationTimeAndPersistsDrafts() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            context,
            AgroClimaDatabase::class.java
        ).build()

        try {
            database.cropCacheDao().upsertAll(
                listOf(
                    sampleCachedCrop.copy(id = "newer", createdAt = "2026-02-01T00:00:00Z"),
                    sampleCachedCrop.copy(id = "older", createdAt = "2026-01-01T00:00:00Z")
                )
            )
            database.cropDraftDao().upsert(
                CropDraftEntity(
                    id = "draft-1",
                    name = "Draft crop",
                    description = null,
                    latitude = null,
                    longitude = null,
                    updatedAt = 1L
                )
            )

            assertEquals(
                listOf("older", "newer"),
                database.cropCacheDao().observeCrops(null, null, "createdAt")
                    .first().map(CropCacheEntity::id)
            )
            assertEquals(
                "Draft crop",
                database.cropDraftDao().observeAll().first().single().name
            )
        } finally {
            database.close()
        }
    }

    @Test
    fun migrationFromVersionOnePreservesCropAndPlantData() = runBlocking {
        val databaseName = "agroclima-migration-test.db"
        context.deleteDatabase(databaseName)
        val databaseFile = context.getDatabasePath(databaseName)
        databaseFile.parentFile?.mkdirs()

        SQLiteDatabase.openOrCreateDatabase(databaseFile, null).use { oldDatabase ->
            oldDatabase.execSQL(
                "CREATE TABLE `crops` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                    "`description` TEXT NOT NULL, `ownerId` TEXT NOT NULL, " +
                    "`locationLatitude` REAL NOT NULL, `locationLongitude` REAL NOT NULL, " +
                    "`health` TEXT NOT NULL, PRIMARY KEY(`id`))"
            )
            oldDatabase.execSQL(
                "CREATE TABLE `plants` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                    "`description` TEXT NOT NULL, `type` TEXT NOT NULL, `age` INTEGER NOT NULL, " +
                    "`locationLatitude` REAL NOT NULL, `locationLongitude` REAL NOT NULL, " +
                    "`health` TEXT NOT NULL, `cropId` TEXT, `speciesId` TEXT, " +
                    "`createdBy` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`cropId`) REFERENCES `crops`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE SET NULL)"
            )
            oldDatabase.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_plants_cropId` ON `plants` (`cropId`)"
            )
            oldDatabase.execSQL(
                "INSERT INTO `crops` VALUES (?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    sampleCrop.id,
                    sampleCrop.name,
                    sampleCrop.description,
                    sampleCrop.ownerId,
                    sampleCrop.locationLatitude,
                    sampleCrop.locationLongitude,
                    sampleCrop.health
                )
            )
            oldDatabase.execSQL(
                "INSERT INTO `plants` VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    samplePlant.id,
                    samplePlant.name,
                    samplePlant.description,
                    samplePlant.type,
                    samplePlant.age,
                    samplePlant.locationLatitude,
                    samplePlant.locationLongitude,
                    samplePlant.health,
                    samplePlant.cropId,
                    samplePlant.speciesId,
                    samplePlant.createdBy
                )
            )
            oldDatabase.execSQL(
                "CREATE TABLE `room_master_table` " +
                    "(`id` INTEGER PRIMARY KEY, `identity_hash` TEXT)"
            )
            oldDatabase.execSQL(
                "INSERT OR REPLACE INTO `room_master_table` (`id`, `identity_hash`) " +
                    "VALUES (42, '7f24776f219a3326199525b51e8e7c2c')"
            )
            oldDatabase.version = 1
        }

        val migrated = Room.databaseBuilder(
            context,
            AgroClimaDatabase::class.java,
            databaseName
        ).addMigrations(
            AgroClimaDatabase.MIGRATION_1_2,
            AgroClimaDatabase.MIGRATION_2_3,
            AgroClimaDatabase.MIGRATION_3_4,
            AgroClimaDatabase.MIGRATION_4_5,
            AgroClimaDatabase.MIGRATION_5_6,
            AgroClimaDatabase.MIGRATION_6_7,
            AgroClimaDatabase.MIGRATION_7_8,
            AgroClimaDatabase.MIGRATION_8_9
        )
            .build()
        try {
            assertEquals(1, migrated.cropDao().count())
            assertEquals(samplePlant, migrated.plantDao().observeById(samplePlant.id).first())
            assertEquals(0, migrated.pendingUploadDao().countPending("CROP", "missing"))
            assertNull(migrated.userDao().getProfile())
            val plantCacheColumns = mutableSetOf<String>()
            migrated.openHelper.readableDatabase
                .query("PRAGMA table_info(`plant_cache`)")
                .use { cursor ->
                    val nameColumn = cursor.getColumnIndexOrThrow("name")
                    while (cursor.moveToNext()) {
                        plantCacheColumns += cursor.getString(nameColumn)
                    }
                }
            assertEquals(true, plantCacheColumns.contains("thumbnailUrl"))
            migrated.userDao().upsert(sampleUser)
            assertEquals(sampleUser, migrated.userDao().getProfile())
        } finally {
            migrated.close()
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

        val sampleUser = UserEntity(
            id = "user-test",
            firstName = "Test",
            lastName = "Farmer",
            usernameEmail = "farmer01",
            alerts = true,
            locationLatitude = -17.39,
            locationLongitude = -66.16,
            city = null,
            country = null,
            createdAt = "2026-01-01T00:00:00Z",
            fetchedAt = 1L
        )

        val sampleCachedCrop = CropCacheEntity(
            id = "cached-crop",
            name = "Cached crop",
            description = null,
            locationLatitude = null,
            locationLongitude = null,
            health = "Healthy",
            plantCount = 0,
            role = "owner",
            createdAt = "2026-01-01T00:00:00Z",
            lastUpdated = "2026-01-01T00:00:00Z",
            thumbnailUrl = null,
            activeAlerts = null,
            photosJson = null,
            fetchedAt = 1L
        )
    }
}