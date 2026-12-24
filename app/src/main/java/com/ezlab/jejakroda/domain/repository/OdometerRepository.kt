package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.OdometerLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface OdometerRepository {
    fun observeOdometerLogs(vehicleId: String): Flow<List<OdometerLog>>
    suspend fun getOdometerLogsAsc(vehicleId: String): List<OdometerLog>
    suspend fun getLatestLog(vehicleId: String): OdometerLog?
    suspend fun recordOdometer(
        log: OdometerLog,
        photoAttachment: MediaAttachment?
    ): AppResult<OdometerLog>

    suspend fun correctOdometerLog(
        vehicleId: String,
        logId: String,
        newOdometerKm: Double,
        reason: String
    ): AppResult<Unit>

    suspend fun resetOdometer(
        vehicleId: String,
        previousPanelKm: Double?,
        newPanelStartKm: Double,
        recordedDate: LocalDate,
        recordedAt: Long,
        notes: String?
    ): AppResult<OdometerLog>

    suspend fun deleteOdometerLog(
        vehicleId: String,
        logId: String
    ): AppResult<Unit>
}
