package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.FuelLog
import kotlinx.coroutines.flow.Flow

interface FuelLogRepository {
    fun observeFuelLogsDesc(vehicleId: String): Flow<List<FuelLog>>
    suspend fun getFuelLogById(id: String): FuelLog?
    suspend fun saveFuelLog(
        log: FuelLog,
        syncOdometer: Boolean,
        recordExpense: Boolean
    ): AppResult<FuelLog>

    suspend fun deleteFuelLog(fuelLogId: String): AppResult<Unit>
}
