package com.ezlab.jejakroda.data.repository

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.data.local.dao.ExpenseCategoryDao
import com.ezlab.jejakroda.data.local.dao.ExpenseDao
import com.ezlab.jejakroda.data.local.dao.MaintenanceLogDao
import com.ezlab.jejakroda.data.local.dao.MaintenanceScheduleDao
import com.ezlab.jejakroda.data.local.dao.MediaAttachmentDao
import com.ezlab.jejakroda.data.local.dao.OdometerDao
import com.ezlab.jejakroda.data.local.dao.ServiceDao
import com.ezlab.jejakroda.data.local.dao.ServiceRecordWithItems
import com.ezlab.jejakroda.data.local.dao.VehicleDao
import com.ezlab.jejakroda.data.local.database.TransactionRunner
import com.ezlab.jejakroda.data.local.entity.ExpenseEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceLogEntity
import com.ezlab.jejakroda.data.local.entity.OdometerLogEntity
import com.ezlab.jejakroda.data.mapper.toDomain
import com.ezlab.jejakroda.data.mapper.toEntity
import com.ezlab.jejakroda.domain.maintenance.OdometerMetricsCalculator
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import com.ezlab.jejakroda.domain.model.MaintenanceActionType
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.ServicePhotoItem
import com.ezlab.jejakroda.domain.model.ServiceRecord
import com.ezlab.jejakroda.domain.model.ServiceType
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import com.ezlab.jejakroda.domain.repository.ServiceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

class ServiceRepositoryImpl(
    private val serviceDao: ServiceDao,
    private val expenseDao: ExpenseDao,
    private val expenseCategoryDao: ExpenseCategoryDao,
    private val maintenanceScheduleDao: MaintenanceScheduleDao,
    private val maintenanceLogDao: MaintenanceLogDao,
    private val odometerDao: OdometerDao,
    private val vehicleDao: VehicleDao,
    private val mediaAttachmentDao: MediaAttachmentDao,
    private val mediaStorageRepository: MediaStorageRepository,
    private val transactionRunner: TransactionRunner,
    private val odometerCalculator: OdometerMetricsCalculator,
    private val dateTimeProvider: DateTimeProvider,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) : ServiceRepository {

    override fun observeServiceRecords(vehicleId: String?): Flow<List<ServiceRecord>> {
        val source = if (vehicleId == null) {
            serviceDao.observeAllWithItems()
        } else {
            serviceDao.observeByVehicleWithItems(vehicleId)
        }
        return source.map { list -> list.map { mapWithPhotos(it) } }
    }

    override fun observeServiceRecordById(serviceRecordId: String): Flow<ServiceRecord?> {
        return serviceDao.observeByIdWithItems(serviceRecordId).map { item ->
            item?.let { mapWithPhotos(it) }
        }
    }

    override suspend fun getServiceRecordById(serviceRecordId: String): ServiceRecord? =
        withContext(dispatchers.io) {
            serviceDao.getByIdWithItems(serviceRecordId)?.let { mapWithPhotos(it) }
        }

    override fun observeMonthlyExpenseTotal(
        vehicleId: String?,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<Double> = expenseDao.observeTotalAmountBetween(vehicleId, startDate, endDate)

    override suspend fun saveServiceRecord(
        record: ServiceRecord,
        syncOdometer: Boolean,
        newAttachments: List<MediaAttachment>,
        removedAttachmentIds: List<String>
    ): AppResult<ServiceRecord> = withContext(dispatchers.io) {
        try {
            val pathsToDelete = mutableListOf<String>()

            transactionRunner.runInTransaction {
                // 1. Upsert header & ganti item servis
                serviceDao.upsertRecord(record.toEntity())
                serviceDao.deleteItemsByServiceRecord(record.id)
                if (record.items.isNotEmpty()) {
                    serviceDao.insertItems(record.items.map { it.toEntity() })
                }

                // 1b. Integrasi Jadwal Perawatan: catat maintenance_logs permanen & update last_done (anti-backdate)
                val nowForMaint = dateTimeProvider.nowMillis()
                record.items
                    .filter { it.scheduleId != null && it.didResetSchedule }
                    .forEach { item ->
                        val schedId = item.scheduleId ?: return@forEach
                        val schedule = maintenanceScheduleDao.getById(schedId)
                        maintenanceLogDao.insert(
                            MaintenanceLogEntity(
                                id = UUID.randomUUID().toString(),
                                vehicleId = record.vehicleId,
                                scheduleId = schedId,
                                componentId = item.componentId ?: schedule?.componentId,
                                serviceRecordId = record.id,
                                componentNameSnapshot = item.itemNameSnapshot,
                                actionType = MaintenanceActionType.REPLACED,
                                performedDate = record.serviceDate,
                                odometerKm = record.odometerKm,
                                cumulativeDistanceKm = record.cumulativeDistanceKm,
                                cost = item.subtotalCost,
                                conditionResult = ConditionStatus.GOOD,
                                notes = item.notes ?: record.workshopName?.let { "Servis di $it" },
                                createdAt = nowForMaint,
                                updatedAt = nowForMaint
                            )
                        )
                        if (schedule != null) {
                            val isNewerOrEqual = schedule.lastDoneDate == null ||
                                !record.serviceDate.isBefore(schedule.lastDoneDate)
                            if (isNewerOrEqual) {
                                maintenanceScheduleDao.updateLastDone(
                                    id = schedId,
                                    odometerKm = record.odometerKm,
                                    cumulativeKm = record.cumulativeDistanceKm,
                                    doneDate = record.serviceDate,
                                    conditionStatus = ConditionStatus.GOOD.name,
                                    updatedAt = nowForMaint
                                )
                            }
                        }
                    }

                // 2. Sinkronisasi odometer opsional (SERVICE_SYNC)
                if (syncOdometer) {
                    val now = dateTimeProvider.nowMillis()
                    val syncLog = OdometerLogEntity(
                        id = UUID.randomUUID().toString(),
                        vehicleId = record.vehicleId,
                        odometerKm = record.odometerKm,
                        cumulativeDistanceKm = record.cumulativeDistanceKm,
                        deltaKm = 0.0,
                        entryType = OdometerEntryType.SERVICE_SYNC,
                        recordedDate = record.serviceDate,
                        recordedAt = now,
                        notes = "Sinkronisasi dari riwayat servis",
                        sourceReferenceId = record.id,
                        createdAt = now,
                        updatedAt = now
                    )
                    odometerDao.insert(syncLog)
                    val recalculated = odometerCalculator.recalculateChain(
                        odometerDao.getByVehicleAsc(record.vehicleId).map { it.toDomain() }
                    )
                    odometerDao.updateAll(recalculated.map { it.toEntity() })
                    recalculated.lastOrNull()?.let { latest ->
                        vehicleDao.updateCurrentOdometer(
                            vehicleId = record.vehicleId,
                            currentOdometerKm = latest.odometerKm,
                            currentCumulativeKm = latest.cumulativeDistanceKm,
                            updatedAt = now
                        )
                    }
                }

                // 3. Sinkronisasi 1:1 ke tabel expenses (anti pencatatan ganda)
                if (record.totalCost > 0.0) {
                    val categoryCode = mapServiceTypeToCategoryCode(record.serviceType)
                    val category = expenseCategoryDao.getByCode(categoryCode)
                        ?: expenseCategoryDao.getByCode("ROUTINE_SERVICE")
                    if (category != null) {
                        val existingExpense = expenseDao.getByServiceRecordId(record.id)
                        val expense = ExpenseEntity(
                            id = existingExpense?.id ?: UUID.randomUUID().toString(),
                            vehicleId = record.vehicleId,
                            categoryId = category.id,
                            sourceType = ExpenseSourceType.SERVICE_RECORD,
                            serviceRecordId = record.id,
                            title = record.workshopName?.let { "Servis • $it" } ?: "Servis Kendaraan",
                            amount = record.totalCost,
                            expenseDate = record.serviceDate,
                            notes = record.notes,
                            createdAt = existingExpense?.createdAt ?: record.createdAt,
                            updatedAt = record.updatedAt
                        )
                        expenseDao.upsert(expense)
                    }
                } else {
                    expenseDao.deleteByServiceRecordId(record.id)
                }

                // 4. Kelola lampiran foto
                removedAttachmentIds.forEach { attId ->
                    mediaAttachmentDao.getById(attId)?.let {
                        pathsToDelete += it.relativePath
                        mediaAttachmentDao.deleteById(attId)
                    }
                }
                newAttachments.forEach { att ->
                    mediaAttachmentDao.insert(att.toEntity())
                }
            }

            pathsToDelete.forEach { mediaStorageRepository.deletePhysicalFile(it) }
            AppResult.Success(record)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal menyimpan riwayat servis", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    override suspend fun deleteServiceRecord(serviceRecordId: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                val pathsToDelete = mutableListOf<String>()
                transactionRunner.runInTransaction {
                    val receiptAtts = mediaAttachmentDao.getByOwner(MediaOwnerType.SERVICE_RECEIPT, serviceRecordId)
                    val condAtts = mediaAttachmentDao.getByOwner(MediaOwnerType.SERVICE_CONDITION, serviceRecordId)
                    val otherAtts = mediaAttachmentDao.getByOwner(MediaOwnerType.SERVICE_OTHER, serviceRecordId)
                    (receiptAtts + condAtts + otherAtts).forEach {
                        pathsToDelete += it.relativePath
                        mediaAttachmentDao.deleteById(it.id)
                    }
                    // ON DELETE CASCADE otomatis menghapus service_record_items & expenses tertaut
                    serviceDao.deleteRecordById(serviceRecordId)
                }
                pathsToDelete.forEach { mediaStorageRepository.deletePhysicalFile(it) }
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menghapus riwayat servis $serviceRecordId", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    private suspend fun mapWithPhotos(item: ServiceRecordWithItems): ServiceRecord {
        val receipts = mediaAttachmentDao.getByOwner(MediaOwnerType.SERVICE_RECEIPT, item.record.id)
        val conditions = mediaAttachmentDao.getByOwner(MediaOwnerType.SERVICE_CONDITION, item.record.id)
        val photos = (receipts + conditions).map { att ->
            ServicePhotoItem(
                attachmentId = att.id,
                absolutePath = mediaStorageRepository.resolveAbsolutePath(att.relativePath),
                ownerType = att.ownerType
            )
        }
        return item.toDomain(photos = photos)
    }

    private fun mapServiceTypeToCategoryCode(serviceType: ServiceType): String = when (serviceType) {
        ServiceType.PERIODIC_SERVICE,
        ServiceType.OIL_CHANGE,
        ServiceType.FILTER_CHANGE,
        ServiceType.TRANSMISSION_SERVICE,
        ServiceType.CHAIN_SERVICE -> "ROUTINE_SERVICE"
        ServiceType.TIRE_CHANGE -> "SPARE_PARTS"
        ServiceType.BRAKE_REPAIR,
        ServiceType.ENGINE_REPAIR,
        ServiceType.ELECTRICAL_SERVICE,
        ServiceType.SUSPENSION_SERVICE -> "REPAIR"
        ServiceType.OTHER -> "OTHER"
    }

    companion object {
        private const val TAG = "ServiceRepositoryImpl"
    }
}
