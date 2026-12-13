package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.local.db.dao.AlertCacheDao
import com.example.agroclima.data.local.db.dao.SeenAlertDao
import com.example.agroclima.data.local.db.entity.AlertCacheEntity
import com.example.agroclima.data.local.db.entity.SeenAlertEntity
import com.example.agroclima.data.remote.api.AlertApi
import com.example.agroclima.domain.model.AlertSeverity
import com.example.agroclima.domain.model.ClimateAlert
import com.example.agroclima.domain.model.CropFilter
import com.example.agroclima.domain.model.CropSort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate

class AlertRepositoryImpl(
    private val api: AlertApi,
    private val cropRepository: CropRepository,
    private val alertDao: AlertCacheDao,
    private val seenAlertDao: SeenAlertDao,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis
) : AlertRepository {
    private val refreshMutex = Mutex()

    override fun observeAlerts(cropId: String?, unseenOnly: Boolean): Flow<List<ClimateAlert>> =
        alertDao.observeAlerts(cropId, unseenOnly).map { rows ->
            rows.map { row ->
                row.alert.toDomain(row.isSeen)
            }
        }

    override fun observeAlert(alertId: String): Flow<ClimateAlert?> =
        alertDao.observeById(alertId).map { row -> row?.alert?.toDomain(row.isSeen) }

    override suspend fun refresh(): AppResult<Unit> =
        refreshMutex.withLock { refreshLocked() }

    private suspend fun refreshLocked(): AppResult<Unit> {
        val filter = CropFilter(sort = CropSort.LAST_UPDATED)
        var page = 1
        var total = 0
        do {
            when (val result = cropRepository.refreshCrops(filter, page, CROP_PAGE_SIZE)) {
                is AppResult.Failure -> return result
                is AppResult.Success -> total = result.data.total
            }
            page += 1
        } while ((page - 1) * CROP_PAGE_SIZE < total)

        val crops = cropRepository.observeCrops(filter).first().take(total)
        val fetchedAt = currentTimeMillis()
        val cachedAlerts = mutableListOf<AlertCacheEntity>()
        for (crop in crops) {
            when (val result = safeApiCall { api.getCropAlerts(crop.id, ALERT_DAYS) }) {
                is AppResult.Failure -> return result
                is AppResult.Success -> {
                    val generatedAt = Instant.parse(result.data.generatedAt)
                    result.data.alerts.forEach { alert ->
                        cachedAlerts += alert.toEntity(
                            cropId = crop.id,
                            cropName = crop.name,
                            generatedAt = generatedAt,
                            fetchedAt = fetchedAt
                        )
                    }
                }
            }
        }
        return safeApiCall {
            alertDao.replaceAll(cachedAlerts)
            seenAlertDao.deleteOlderThan(fetchedAt - SEEN_RETENTION_MILLIS)
        }
    }

    override suspend fun markSeen(alertId: String) {
        seenAlertDao.markSeen(SeenAlertEntity(alertId, currentTimeMillis()))
    }

    private fun com.example.agroclima.data.remote.dto.ClimateAlertDto.toEntity(
        cropId: String,
        cropName: String,
        generatedAt: Instant,
        fetchedAt: Long
    ) = AlertCacheEntity(
        id = id,
        cropId = cropId,
        cropName = cropName,
        plantId = plantId,
        plantName = plantName,
        date = date,
        metric = metric,
        condition = condition,
        observed = observed,
        limitValue = limit,
        unit = unit,
        severity = severity,
        message = message.orEmpty(),
        generatedAt = generatedAt.toString(),
        fetchedAt = fetchedAt
    )

    private fun AlertCacheEntity.toDomain(seen: Boolean) = ClimateAlert(
        id = id,
        cropId = cropId,
        cropName = cropName,
        plantId = plantId,
        plantName = plantName,
        date = LocalDate.parse(date),
        metric = metric,
        condition = condition,
        observed = observed,
        limit = limitValue,
        unit = unit,
        severity = AlertSeverity.fromApi(severity),
        message = message,
        seen = seen,
        generatedAt = Instant.parse(generatedAt),
        fetchedAtMillis = fetchedAt
    )

    private companion object {
        const val CROP_PAGE_SIZE = 100
        const val ALERT_DAYS = 7
        const val SEEN_RETENTION_MILLIS = 30L * 24L * 60L * 60L * 1000L
    }
}
