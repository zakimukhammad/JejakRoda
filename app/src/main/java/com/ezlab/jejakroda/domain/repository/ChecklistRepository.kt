package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.VehicleChecklist
import kotlinx.coroutines.flow.Flow

interface ChecklistRepository {
    fun observeChecklists(vehicleId: String): Flow<List<VehicleChecklist>>
    suspend fun saveChecklist(checklist: VehicleChecklist): AppResult<VehicleChecklist>
    suspend fun deleteChecklist(checklistId: String): AppResult<Unit>
}
