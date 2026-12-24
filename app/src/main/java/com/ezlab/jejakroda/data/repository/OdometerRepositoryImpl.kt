package com.ezlab.jejakroda.data.repository

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.data.local.dao.MediaAttachmentDao
import com.ezlab.jejakroda.data.local.dao.OdometerDao
import com.ezlab.jejakroda.data.local.dao.VehicleDao
import com.ezlab.jejakroda.data.local.database.TransactionRunner
import com.ezlab.jejakroda.data.mapper.toDomain
import com.ezlab.jejakroda.data.mapper.toEntity
import com.ezlab.jejakroda.domain.maintenance.OdometerMetricsCalculator
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.OdometerLog
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import com.ezlab.jejakroda.domain.repository.OdometerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

class OdometerRepositoryImpl(
    private val odometerDao: OdometerDao,
    private val vehicleDao: VehicleDao,
    private val mediaAttachmentDao: MediaAttachmentDao,
    private val mediaStorageRepository: MediaStorageRepository,
    private val transactionRunner: TransactionRunner,
    private val calculator: OdometerMetricsCalculator,
    private val dateTimeProvider: DateTimeProvider,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) : OdometerRepository {

    override fun observeOdometerLogs(vehicleId: String): Flow<List<OdometerLog>> {
        return odometerDao.observeByVehicle(vehicleId).map { entities ->
            entities.map { entity ->
                val photoPath = entity.photoAttachmentId?.let { id ->
                    mediaAttachmentDao.getById(id)?.relativePath?.let(mediaStorageRepository::resolveAbsolutePath)
                }
                entity.toDomain(photoAbsolutePath = photoPath)
            }
        }
    }

    override suspend fun getOdometerLogsAsc(vehicleId: String): List<OdometerLog> =
        withContext(dispatchers.io) {
            odometerDao.getByVehicleAsc(vehicleId).map { it.toDomain() }
        }

    override suspend fun getLatestLog(vehicleId: String): OdometerLog? =
        withContext(dispatchers.io) {
            odometerDao.getLatestForVehicle(vehicleId)?.toDomain()
        }

    override suspend fun recordOdometer(
        log: OdometerLog,
        photoAttachment: MediaAttachment?
    ): AppResult<OdometerLog> = withContext(dispatchers.io) {
        try {
            transactionRunner.runInTransaction {
                odometerDao.insert(log.toEntity())
                if (photoAttachment != null) {
                    mediaAttachmentDao.insert(photoAttachment.toEntity())
                }
                syncChainAndVehicleLocked(log.vehicleId)
            }
            AppResult.Success(log)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal mencatat odometer", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    override suspend fun correctOdometerLog(
        vehicleId: String,
        logId: String,
        newOdometerKm: Double,
        reason: String
    ): AppResult<Unit> = withContext(dispatchers.io) {
        try {
            transactionRunner.runInTransaction {
                val existing = odometerDao.getById(logId)
                    ?: throw NoSuchElementException("Odometer log $logId tidak ditemukan")
                val updatedNote = buildString {
                    if (!existing.notes.isNullOrBlank()) {
                        append(existing.notes)
                        append(" • ")
                    }
                    append("Koreksi: ")
                    append(reason)
                }
                val updated = existing.copy(
                    odometerKm = newOdometerKm,
                    entryType = if (existing.entryType == OdometerEntryType.INITIAL ||
                        existing.entryType == OdometerEntryType.RESET_OR_REPLACEMENT
                    ) {
                        existing.entryType
                    } else {
                        OdometerEntryType.CORRECTION
                    },
                    notes = updatedNote,
                    updatedAt = dateTimeProvider.nowMillis()
                )
                odometerDao.updateAll(listOf(updated))
                syncChainAndVehicleLocked(vehicleId)
            }
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal mengoreksi odometer $logId", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    override suspend fun resetOdometer(
        vehicleId: String,
        previousPanelKm: Double?,
        newPanelStartKm: Double,
        recordedDate: LocalDate,
        recordedAt: Long,
        notes: String?
    ): AppResult<OdometerLog> = withContext(dispatchers.io) {
        try {
            val now = dateTimeProvider.nowMillis()
            val resetLog = OdometerLog(
                id = UUID.randomUUID().toString(),
                vehicleId = vehicleId,
                odometerKm = newPanelStartKm,
                cumulativeDistanceKm = 0.0, // dihitung ulang di syncChainAndVehicleLocked
                deltaKm = 0.0,
                entryType = OdometerEntryType.RESET_OR_REPLACEMENT,
                previousPanelKm = previousPanelKm,
                recordedDate = recordedDate,
                recordedAt = recordedAt,
                notes = notes,
                createdAt = now,
                updatedAt = now
            )
            var finalSaved = resetLog
            transactionRunner.runInTransaction {
                odometerDao.insert(resetLog.toEntity())
                val recalculated = syncChainAndVehicleLocked(vehicleId)
                finalSaved = recalculated.firstOrNull { it.id == resetLog.id } ?: resetLog
            }
            AppResult.Success(finalSaved)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal mencatat reset odometer", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    override suspend fun deleteOdometerLog(
        vehicleId: String,
        logId: String
    ): AppResult<Unit> = withContext(dispatchers.io) {
        try {
            val pathsToDelete = mutableListOf<String>()
            transactionRunner.runInTransaction {
                val attachments = mediaAttachmentDao.getByOwner(MediaOwnerType.ODOMETER_PHOTO, logId)
                pathsToDelete += attachments.map { it.relativePath }
                mediaAttachmentDao.deleteByOwner(MediaOwnerType.ODOMETER_PHOTO, logId)
                odometerDao.deleteById(logId)
                syncChainAndVehicleLocked(vehicleId)
            }
            pathsToDelete.forEach { mediaStorageRepository.deletePhysicalFile(it) }
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal menghapus odometer $logId", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    /**
     * Harus dipanggil di dalam Room transaction.
     * Menghitung ulang seluruh rantai deltaKm & cumulativeDistanceKm dan menyinkronkan tabel vehicles.
     */
    private suspend fun syncChainAndVehicleLocked(vehicleId: String): List<OdometerLog> {
        val rawAsc = odometerDao.getByVehicleAsc(vehicleId).map { it.toDomain() }
        if (rawAsc.isEmpty()) return emptyList()

        val recalculated = calculator.recalculateChain(rawAsc)
        odometerDao.updateAll(recalculated.map { it.toEntity() })

        val latest = recalculated.last()
        vehicleDao.updateCurrentOdometer(
            vehicleId = vehicleId,
            currentOdometerKm = latest.odometerKm,
            currentCumulativeKm = latest.cumulativeDistanceKm,
            updatedAt = dateTimeProvider.nowMillis()
        )
        return recalculated
    }

    companion object {
        private const val TAG = "OdometerRepositoryImpl"
    }
}
