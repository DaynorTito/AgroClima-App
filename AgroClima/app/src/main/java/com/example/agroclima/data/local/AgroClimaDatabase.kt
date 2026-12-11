package com.example.agroclima.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.agroclima.data.local.db.dao.UserDao
import com.example.agroclima.data.local.db.dao.CropCacheDao
import com.example.agroclima.data.local.db.dao.CropDraftDao
import com.example.agroclima.data.local.db.dao.PendingUploadDao
import com.example.agroclima.data.local.db.dao.PlantCareDao
import com.example.agroclima.data.local.db.dao.PlantCacheDao
import com.example.agroclima.data.local.db.entity.CropCacheEntity
import com.example.agroclima.data.local.db.entity.CropDraftEntity
import com.example.agroclima.data.local.db.entity.UserEntity
import com.example.agroclima.data.local.db.entity.PendingUploadEntity
import com.example.agroclima.data.local.db.entity.PlantCareEntity
import com.example.agroclima.data.local.db.entity.PlantCacheEntity

@Database(
    entities = [
        CropEntity::class,
        PlantEntity::class,
        UserEntity::class,
        CropCacheEntity::class,
        CropDraftEntity::class,
        PendingUploadEntity::class,
        PlantCareEntity::class,
        PlantCacheEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class AgroClimaDatabase : RoomDatabase() {
    abstract fun cropDao(): CropDao
    abstract fun plantDao(): PlantDao
    abstract fun userDao(): UserDao
    abstract fun cropCacheDao(): CropCacheDao
    abstract fun cropDraftDao(): CropDraftDao
    abstract fun pendingUploadDao(): PendingUploadDao
    abstract fun plantCareDao(): PlantCareDao
    abstract fun plantCacheDao(): PlantCacheDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_profile` (
                        `id` TEXT NOT NULL,
                        `firstName` TEXT NOT NULL,
                        `lastName` TEXT NOT NULL,
                        `usernameEmail` TEXT NOT NULL,
                        `alerts` INTEGER NOT NULL,
                        `locationLatitude` REAL NOT NULL,
                        `locationLongitude` REAL NOT NULL,
                        `city` TEXT,
                        `country` TEXT,
                        `createdAt` TEXT NOT NULL,
                        `fetchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }

        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `crop_cache` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT,
                        `locationLatitude` REAL,
                        `locationLongitude` REAL,
                        `health` TEXT NOT NULL,
                        `plantCount` INTEGER NOT NULL,
                        `role` TEXT NOT NULL,
                        `createdAt` TEXT NOT NULL,
                        `lastUpdated` TEXT NOT NULL,
                        `thumbnailUrl` TEXT,
                        `activeAlerts` INTEGER,
                        `photosJson` TEXT,
                        `fetchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_crop_cache_name` ON `crop_cache` (`name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_crop_cache_health` ON `crop_cache` (`health`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_crop_cache_lastUpdated` ON `crop_cache` (`lastUpdated`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `crop_drafts` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT,
                        `latitude` REAL,
                        `longitude` REAL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pending_uploads` (
                        `id` TEXT NOT NULL,
                        `ownerType` TEXT NOT NULL,
                        `ownerId` TEXT NOT NULL,
                        `filePath` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `attempts` INTEGER NOT NULL,
                        `lastErrorCode` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_uploads_ownerType` ON `pending_uploads` (`ownerType`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_uploads_ownerId` ON `pending_uploads` (`ownerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_uploads_status` ON `pending_uploads` (`status`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `plant_care` (
                        `plantId` TEXT NOT NULL,
                        `json` TEXT NOT NULL,
                        `fetchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`plantId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `plant_cache` (
                        `id` TEXT NOT NULL,
                        `cropId` TEXT,
                        `name` TEXT NOT NULL,
                        `description` TEXT,
                        `type` TEXT NOT NULL,
                        `age` INTEGER,
                        `locationLatitude` REAL NOT NULL,
                        `locationLongitude` REAL NOT NULL,
                        `health` TEXT NOT NULL,
                        `speciesId` TEXT,
                        `environmentRequirementsJson` TEXT,
                        `photosJson` TEXT,
                        `createdAt` TEXT NOT NULL,
                        `lastUpdated` TEXT NOT NULL,
                        `fetchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_plant_cache_cropId` ON `plant_cache` (`cropId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_plant_cache_name` ON `plant_cache` (`name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_plant_cache_lastUpdated` ON `plant_cache` (`lastUpdated`)")
            }
        }

        @Volatile
        private var instance: AgroClimaDatabase? = null

        fun getInstance(context: Context): AgroClimaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AgroClimaDatabase::class.java,
                    "agroclima.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6
                    )
                    .build()
                    .also { instance = it }
            }
    }
}