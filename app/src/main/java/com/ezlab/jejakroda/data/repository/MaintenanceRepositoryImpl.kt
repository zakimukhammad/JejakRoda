package com.ezlab.jejakroda.data.repository

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.data.local.dao.MaintenanceComponentDao
import com.ezlab.jejakroda.data.local.dao.MaintenanceLogDao
import com.ezlab.jejakroda.data.local.dao.MaintenanceScheduleDao
import com.ezlab.jejakroda.data.local.dao.NotificationDispatchLogDao
import com.ezlab.jejakroda.data.local.database.TransactionRunner
import com.ezlab.jejakroda.data.local.entity.MaintenanceLogEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceScheduleEntity
import com.ezlab.jejakroda.data.mapper.toDomain
import com.ezlab.jejakroda.data.mapper.toEntity
import com.ezlab.jejakroda.domain.maintenance.MaintenanceTemplates
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.MaintenanceActionType
import com.ezlab.jejakroda.domain.model.MaintenanceComponent
import com.ezlab.jejakroda.domain.model.MaintenanceLog
import com.ezlab.jejakroda.domain.model.MaintenanceSchedule
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleType
import com.ezlab.jejakroda.domain.repository.MaintenanceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

class MaintenanceRepositoryImpl(
    private val componentDao: MaintenanceComponentDao,
    private val scheduleDao: MaintenanceScheduleDao,
    private val logDao: MaintenanceLogDao,
    private val notificationDispatchLogDao: NotificationDispatchLogDao,
    private val transactionRunner: TransactionRunner,
    private val dateTimeProvider: DateTimeProvider,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) : MaintenanceRepository {

    override fun observeComponents(vehicleType: VehicleType?): Flow<List<MaintenanceComponent>> {
        return componentDao.observeComponents(vehicleType).map { list -> list.map { it.toDomain() } }
    }

    override fun observeSchedules(vehicleId: String?): Flow<List<MaintenanceSchedule>> {
        val flow = if (vehicleId == null) {
            scheduleDao.observeAllActive()
        } else {
            scheduleDao.observeActiveByVehicle(vehicleId)
        }
        return flow.map { list -> list.map { it.toDomain() } }
    }

    override fun observeScheduleById(scheduleId: String): Flow<MaintenanceSchedule?> {
        return scheduleDao.observeById(scheduleId).map { it?.toDomain() }
    }

    override suspend fun getScheduleById(scheduleId: String): MaintenanceSchedule? =
        withContext(dispatchers.io) {
            scheduleDao.getById(scheduleId)?.toDomain()
        }

    override fun observeLogsBySchedule(scheduleId: String): Flow<List<MaintenanceLog>> {
        return logDao.observeBySchedule(scheduleId).map { list -> list.map { it.toDomain() } }
    }

    override fun observeLogsByVehicle(vehicleId: String): Flow<List<MaintenanceLog>> {
        return logDao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }
    }

    override fun observeLogsByVehicleOrAll(vehicleId: String?): Flow<List<MaintenanceLog>> {
        return logDao.observeByVehicleOrAll(vehicleId).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun applyTemplatesForVehicle(vehicle: Vehicle): AppResult<Int> =
        withContext(dispatchers.io) {
            try {
                val templates = MaintenanceTemplates.forVehicleType(vehicle.vehicleType)
                val now = dateTimeProvider.nowMillis()
                val today = dateTimeProvider.today()

                var addedCount = 0
                transactionRunner.runInTransaction {
                    // Pastikan template master sudah tersedia
                    componentDao.insertAll(templates.map { it.copy(createdAt = now, updatedAt = now).toEntity() })

                    val existingComponentIds = scheduleDao.getActiveByVehicle(vehicle.id)
                        .mapNotNull { it.componentId }
                        .toSet()

                    val toInsert = templates
                        .filterNot { it.id in existingComponentIds }
                        .map { tpl ->
                            MaintenanceScheduleEntity(
                                id = UUID.randomUUID().toString(),
                                vehicleId = vehicle.id,
                                componentId = tpl.id,
                                customName = tpl.name,
                                trackingMode = tpl.defaultTrackingMode,
                                intervalKm = tpl.defaultIntervalKm,
                                intervalMonths = tpl.defaultIntervalMonths,
                                intervalDays = tpl.defaultIntervalDays,
                                lastDoneOdometerKm = vehicle.currentOdometerKm,
                                lastDoneCumulativeKm = vehicle.currentCumulativeKm,
                                lastDoneDate = today,
                                lastConditionStatus = ConditionStatus.GOOD,
                                warningThresholdPercent = null,
                                reminderBeforeKm = null,
                                reminderBeforeDays = null,
                                isReminderEnabled = true,
                                isActive = true,
                                notes = tpl.description,
                                createdAt = now,
                                updatedAt = now
                            )
                        }
                    if (toInsert.isNotEmpty()) {
                        scheduleDao.insertAll(toInsert)
                        addedCount = toInsert.size
                    }
                }
                AppResult.Success(addedCount)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menerapkan template perawatan", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun saveSchedule(schedule: MaintenanceSchedule): AppResult<MaintenanceSchedule> =
        withContext(dispatchers.io) {
            try {
                scheduleDao.upsert(schedule.toEntity())
                AppResult.Success(schedule)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menyimpan jadwal perawatan", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun deleteSchedule(scheduleId: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                // ON DELETE SET NULL pada maintenance_logs menjaga histori tetap permanen
                scheduleDao.deleteById(scheduleId)
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menghapus jadwal $scheduleId", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun toggleReminder(scheduleId: String, enabled: Boolean): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                scheduleDao.setReminderEnabled(scheduleId, enabled, dateTimeProvider.nowMillis())
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal mengubah toggle pengingat $scheduleId", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun markComponentReplaced(
        vehicle: Vehicle,
        schedule: MaintenanceSchedule,
        performedDate: LocalDate,
        odometerKm: Double,
        cost: Double,
        conditionResult: ConditionStatus?,
        notes: String?
    ): AppResult<MaintenanceLog> = withContext(dispatchers.io) {
        try {
            val now = dateTimeProvider.nowMillis()
            val cumulativeKm = if (odometerKm >= vehicle.currentOdometerKm) {
                vehicle.currentCumulativeKm + (odometerKm - vehicle.currentOdometerKm)
            } else {
                val diff = vehicle.currentOdometerKm - odometerKm
                (vehicle.currentCumulativeKm - diff).coerceAtLeast(0.0)
            }

            val logEntity = MaintenanceLogEntity(
                id = UUID.randomUUID().toString(),
                vehicleId = vehicle.id,
                scheduleId = schedule.id,
                componentId = schedule.componentId,
                serviceRecordId = null,
                componentNameSnapshot = schedule.customName,
                actionType = MaintenanceActionType.REPLACED,
                performedDate = performedDate,
                odometerKm = odometerKm,
                cumulativeDistanceKm = cumulativeKm,
                cost = cost,
                conditionResult = conditionResult,
                notes = notes,
                createdAt = now,
                updatedAt = now
            )

            transactionRunner.runInTransaction {
                logDao.insert(logEntity)
                // Hanya perbarui last_done jadwal jika tanggal penggantian >= tanggal terakhir jadwal (proteksi backdate)
                val shouldUpdateSchedule = schedule.lastDoneDate == null ||
                    !performedDate.isBefore(schedule.lastDoneDate)
                if (shouldUpdateSchedule) {
                    scheduleDao.updateLastDone(
                        id = schedule.id,
                        odometerKm = odometerKm,
                        cumulativeKm = cumulativeKm,
                        doneDate = performedDate,
                        conditionStatus = conditionResult?.name,
                        updatedAt = now
                    )
                    // Bersihkan log notifikasi siklus lama agar siklus berikutnya mulai bersih
                    notificationDispatchLogDao.deleteByTarget(schedule.id)
                }
            }
            AppResult.Success(logEntity.toDomain())
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal menandai komponen sudah diganti", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    companion object {
        private const val TAG = "MaintenanceRepositoryImpl"
    }
}
