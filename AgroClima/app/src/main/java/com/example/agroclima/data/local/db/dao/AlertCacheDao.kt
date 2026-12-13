package com.example.agroclima.data.local.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.agroclima.data.local.db.entity.AlertCacheEntity
import com.example.agroclima.data.local.db.entity.SeenAlertEntity
import kotlinx.coroutines.flow.Flow

data class AlertWithSeen(
    @Embedded val alert: AlertCacheEntity,
    @ColumnInfo(name = "isSeen") val isSeen: Boolean
)

@Dao
interface AlertCacheDao {
    @Query(
        """
        SELECT a.*, CASE WHEN s.alertId IS NULL THEN 0 ELSE 1 END AS isSeen
        FROM alert_cache AS a
        LEFT JOIN seen_alerts AS s ON s.alertId = a.id
        WHERE (:cropId IS NULL OR a.cropId = :cropId)
        AND (:unseenOnly = 0 OR s.alertId IS NULL)
        ORDER BY a.date ASC, a.plantName COLLATE NOCASE ASC
        """
    )
    fun observeAlerts(cropId: String?, unseenOnly: Boolean): Flow<List<AlertWithSeen>>

    @Query(
        """
        SELECT a.*, CASE WHEN s.alertId IS NULL THEN 0 ELSE 1 END AS isSeen
        FROM alert_cache AS a
        LEFT JOIN seen_alerts AS s ON s.alertId = a.id
        WHERE a.id = :alertId
        """
    )
    fun observeById(alertId: String): Flow<AlertWithSeen?>

    @Upsert
    suspend fun upsertAll(alerts: List<AlertCacheEntity>)

    @Query("DELETE FROM alert_cache")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(alerts: List<AlertCacheEntity>) {
        deleteAll()
        if (alerts.isNotEmpty()) upsertAll(alerts)
    }
}

@Dao
interface SeenAlertDao {
    @Upsert
    suspend fun markSeen(alert: SeenAlertEntity)

    @Query("DELETE FROM seen_alerts WHERE seenAt < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM seen_alerts")
    suspend fun deleteAll()
}
