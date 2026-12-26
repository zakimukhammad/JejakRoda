package com.ezlab.jejakroda.data.repository

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.data.local.dao.ExpenseCategoryDao
import com.ezlab.jejakroda.data.local.dao.ExpenseDao
import com.ezlab.jejakroda.data.local.dao.FuelLogDao
import com.ezlab.jejakroda.data.local.dao.OdometerDao
import com.ezlab.jejakroda.data.local.dao.VehicleDao
import com.ezlab.jejakroda.data.local.database.TransactionRunner
import com.ezlab.jejakroda.data.local.entity.ExpenseEntity
import com.ezlab.jejakroda.data.local.entity.OdometerLogEntity
import com.ezlab.jejakroda.data.mapper.toDomain
import com.ezlab.jejakroda.data.mapper.toEntity
import com.ezlab.jejakroda.domain.maintenance.FuelEfficiencyCalculator
import com.ezlab.jejakroda.domain.maintenance.OdometerMetricsCalculator
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import com.ezlab.jejakroda.domain.model.FuelLog
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.repository.FuelLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class FuelLogRepositoryImpl(
    private val fuelLogDao: FuelLogDao,
    private val vehicleDao: VehicleDao,
    private val odometerDao: OdometerDao,
    private val expenseDao: ExpenseDao,
    private val expenseCategoryDao: ExpenseCategoryDao,
    private val fuelEfficiencyCalculator: FuelEfficiencyCalculator,
    private val odometerMetricsCalculator: OdometerMetricsCalculator,
    private val transactionRunner: TransactionRunner,
    private val dateTimeProvider: DateTimeProvider,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) : FuelLogRepository {

    override fun observeFuelLogsDesc(vehicleId: String): Flow<List<FuelLog>> {
        return fuelLogDao.observeByVehicleDesc(vehicleId).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getFuelLogById(id: String): FuelLog? = withContext(dispatchers.io) {
        fuelLogDao.getById(id)?.toDomain()
    }

    override suspend fun saveFuelLog(
        log: FuelLog,
        syncOdometer: Boolean,
        recordExpense: Boolean
    ): AppResult<FuelLog> = withContext(dispatchers.io) {
        try {
            val saved = transactionRunner.runInTransaction {
                val now = dateTimeProvider.nowMillis()
                fuelLogDao.upsert(log.toEntity())

                // 1. Hitung ulang seluruh rantai efisiensi BBM kendaraan secara atomik
                val recalculated = recalculateFuelChainLocked(log.vehicleId)
                val finalLog = recalculated.firstOrNull { it.id == log.id } ?: log

                // 2. Sinkronisasi odometer opsional (FUEL_SYNC) jika angka lebih maju dari posisi terakhir
                if (syncOdometer) {
                    val vehicle = vehicleDao.getById(log.vehicleId)
                    val latestOdo = odometerDao.getLatestForVehicle(log.vehicleId)
                    if (vehicle != null && log.odometerKm > vehicle.currentOdometerKm &&
                        (latestOdo == null || !log.refuelDate.isBefore(latestOdo.recordedDate))
                    ) {
                        val delta = log.odometerKm - vehicle.currentOdometerKm
                        val newCumulative = vehicle.currentCumulativeKm + delta
                        odometerDao.insert(
                            OdometerLogEntity(
                                id = UUID.randomUUID().toString(),
                                vehicleId = log.vehicleId,
                                odometerKm = log.odometerKm,
                                cumulativeDistanceKm = newCumulative,
                                deltaKm = delta,
                                entryType = OdometerEntryType.FUEL_SYNC,
                                recordedDate = log.refuelDate,
                                recordedAt = now,
                                notes = "Sinkronisasi pengisian ${log.fuelType}",
                                sourceReferenceId = log.id,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                        val chainAsc = odometerDao.getByVehicleAsc(log.vehicleId).map { it.toDomain() }
                        val recalculatedOdo = odometerMetricsCalculator.recalculateChain(chainAsc)
                        odometerDao.updateAll(recalculatedOdo.map { it.toEntity() })
                        val newest = recalculatedOdo.lastOrNull()
                        if (newest != null) {
                            vehicleDao.updateCurrentOdometer(
                                vehicleId = log.vehicleId,
                                currentOdometerKm = newest.odometerKm,
                                currentCumulativeKm = newest.cumulativeDistanceKm,
                                updatedAt = now
                            )
                        }
                    }
                }

                // 3. Sinkronisasi 1:1 ke tabel expenses (anti pencatatan ganda via UNIQUE fuel_log_id)
                val existingExpense = expenseDao.getByFuelLogId(log.id)
                if (recordExpense && log.totalCost > 0.0) {
                    val fuelCat = expenseCategoryDao.getByCode("FUEL")
                        ?: expenseCategoryDao.getByCode("OTHER")
                    if (fuelCat != null) {
                        expenseDao.upsert(
                            ExpenseEntity(
                                id = existingExpense?.id ?: UUID.randomUUID().toString(),
                                vehicleId = log.vehicleId,
                                categoryId = fuelCat.id,
                                sourceType = ExpenseSourceType.FUEL_LOG,
                                serviceRecordId = null,
                                documentId = null,
                                fuelLogId = log.id,
                                title = "Isi BBM • ${log.fuelType} (${String.format("%.2f", log.volumeLiters)} L)",
                                amount = log.totalCost,
                                expenseDate = log.refuelDate,
                                notes = log.notes,
                                createdAt = existingExpense?.createdAt ?: now,
                                updatedAt = now
                            )
                        )
                    }
                } else if (existingExpense != null) {
                    expenseDao.deleteByFuelLogId(log.id)
                }

                finalLog
            }
            AppResult.Success(saved)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal menyimpan catatan BBM", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    override suspend fun deleteFuelLog(fuelLogId: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                transactionRunner.runInTransaction {
                    val existing = fuelLogDao.getById(fuelLogId) ?: return@runInTransaction
                    // Hapus log BBM -> expenses tertaut otomatis terhapus (ON DELETE CASCADE)
                    fuelLogDao.deleteById(fuelLogId)
                    // Hitung ulang efisiensi seluruh baris BBM tersisa agar rantai tetap akurat
                    recalculateFuelChainLocked(existing.vehicleId)
                }
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menghapus catatan BBM", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    private suspend fun recalculateFuelChainLocked(vehicleId: String): List<FuelLog> {
        val allAsc = fuelLogDao.getAllByVehicleAsc(vehicleId).map { it.toDomain() }
        if (allAsc.isEmpty()) return emptyList()
        val calc = fuelEfficiencyCalculator.recalculateChain(allAsc)
        fuelLogDao.upsertAll(calc.updatedLogsAsc.map { it.toEntity() })
        return calc.updatedLogsAsc
    }

    companion object {
        private const val TAG = "FuelLogRepositoryImpl"
    }
}
