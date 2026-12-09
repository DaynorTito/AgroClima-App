package com.example.agroclima.data.local.db

import androidx.room.RoomDatabase
import com.example.agroclima.data.session.LocalDataCleaner

class RoomDataCleaner(
    private val database: RoomDatabase
) : LocalDataCleaner {
    override suspend fun clear() {
        database.clearAllTables()
    }
}
