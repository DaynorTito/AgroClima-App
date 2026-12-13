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
import com.example.agroclima.data.local.db.dao.ForecastCacheDao
import com.example.agroclima.data.local.db.dao.AlertCacheDao
import com.example.agroclima.data.local.db.dao.SeenAlertDao
import com.example.agroclima.data.local.db.entity.CropCacheEntity
import com.example.agroclima.data.local.db.entity.CropDraftEntity
import com.example.agroclima.data.local.db.entity.UserEntity
import com.example.agroclima.data.local.db.entity.PendingUploadEntity
import com.example.agroclima.data.local.db.entity.PlantCareEntity
import com.example.agroclima.data.local.db.entity.PlantCacheEntity
import com.example.agroclima.data.local.db.entity.ForecastCacheEntity
import com.example.agroclima.data.local.db.entity.AlertCacheEntity
import com.example.agroclima.data.local.db.entity.SeenAlertEntity

@Database(
    entities = [
        CropEntity::class,
        PlantEntity::class,
        UserEntity::class,
        CropCacheEntity::class,
        CropDraftEntity::class,
        PendingUploadEntity::class,
        PlantCareEntity::class,
        PlantCacheEntity::class,
        ForecastCacheEntity::class,
        AlertCacheEntity::class,
        SeenAlertEntity::class
    ],
    version = 9,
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
    abstract fun forecastCacheDao(): ForecastCacheDao
    abstract fun alertCacheDao(): AlertCacheDao
    abstract fun seenAlertDao(): SeenAlertDao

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
                        `cropId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT,
                        `type` TEXT NOT NULL,
                        `age` INTEGER,
                        `locationLatitude` REAL NOT NULL,
                        `locationLongitude` REAL NOT NULL,
                        `health` TEXT NOT NULL,
                        `speciesId` TEXT,
                        `speciesCommonName` TEXT,
                        `speciesScientificName` TEXT,
                        `environmentRequirementsJson` TEXT,
                        `photosJson` TEXT,
                        `createdAt` TEXT NOT NULL,
                        `lastUpdated` TEXT NOT NULL,
                        `fetchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_plant_cache_cropId` ON `plant_cache` (`cropId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_plant_cache_name` ON `plant_cache` (`name`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_plant_cache_lastUpdated` ON `plant_cache` (`lastUpdated`)"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `forecast_cache` (
                        `scopeKey` TEXT NOT NULL,
                        `range` TEXT NOT NULL,
                        `json` TEXT NOT NULL,
                        `fetchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`scopeKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `alert_cache` (
                        `id` TEXT NOT NULL,
                        `cropId` TEXT NOT NULL,
                        `cropName` TEXT NOT NULL,
                        `plantId` TEXT NOT NULL,
                        `plantName` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `metric` TEXT NOT NULL,
                        `condition` TEXT NOT NULL,
                        `observed` REAL NOT NULL,
                        `limitValue` REAL NOT NULL,
                        `unit` TEXT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `generatedAt` TEXT NOT NULL,
                        `fetchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alert_cache_cropId` ON `alert_cache` (`cropId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alert_cache_date` ON `alert_cache` (`date`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `seen_alerts` (
                        `alertId` TEXT NOT NULL,
                        `seenAt` INTEGER NOT NULL,
                        PRIMARY KEY(`alertId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `plant_cache` ADD COLUMN `thumbnailUrl` TEXT")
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
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .build()
                    .also { instance = it }
            }
    }
}