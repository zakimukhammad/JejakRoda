package com.ezlab.jejakroda.data.repository

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.data.local.dao.ChecklistDao
import com.ezlab.jejakroda.data.local.database.TransactionRunner
import com.ezlab.jejakroda.data.mapper.toDomain
import com.ezlab.jejakroda.data.mapper.toEntity
import com.ezlab.jejakroda.domain.model.VehicleChecklist
import com.ezlab.jejakroda.domain.repository.ChecklistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

class ChecklistRepositoryImpl(
    private val checklistDao: ChecklistDao,
    private val transactionRunner: TransactionRunner,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) : ChecklistRepository {

    override fun observeChecklists(vehicleId: String): Flow<List<VehicleChecklist>> {
        return combine(
            checklistDao.observeChecklistsByVehicle(vehicleId),
            checklistDao.observeItemsByVehicle(vehicleId)
        ) { headers, allItems ->
            val itemsByChecklist = allItems.groupBy { it.checklistId }
            headers.map { header ->
                header.toDomain(
                    items = itemsByChecklist[header.id].orEmpty().map { it.toDomain() }
                )
            }
        }
    }

    override suspend fun saveChecklist(checklist: VehicleChecklist): AppResult<VehicleChecklist> =
        withContext(dispatchers.io) {
            try {
                transactionRunner.runInTransaction {
                    checklistDao.upsertChecklist(checklist.toEntity())
                    checklistDao.deleteItemsByChecklistId(checklist.id)
                    if (checklist.items.isNotEmpty()) {
                        checklistDao.insertItems(checklist.items.map { it.toEntity() })
                    }
                }
                AppResult.Success(checklist)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menyimpan checklist pemeriksaan", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun deleteChecklist(checklistId: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                checklistDao.deleteChecklistById(checklistId)
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menghapus checklist pemeriksaan", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    companion object {
        private const val TAG = "ChecklistRepositoryImpl"
    }
}
