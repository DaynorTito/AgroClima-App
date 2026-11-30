package com.example.agroclima.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CropEntity::class, PlantEntity::class], version = 1, exportSchema = true)
abstract class AgroClimaDatabase : RoomDatabase() {
    abstract fun cropDao(): CropDao
    abstract fun plantDao(): PlantDao

    companion object {
        @Volatile
        private var instance: AgroClimaDatabase? = null

        fun getInstance(context: Context): AgroClimaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AgroClimaDatabase::class.java,
                    "agroclima.db"
                ).build().also { instance = it }
            }
    }
}