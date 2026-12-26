package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.MaintenanceComponent
import com.ezlab.jejakroda.domain.model.MaintenanceLog
import com.ezlab.jejakroda.domain.model.MaintenanceSchedule
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface MaintenanceRepository {
    fun observeComponents(vehicleType: VehicleType? = null): Flow<List<MaintenanceComponent>>
    fun observeSchedules(vehicleId: String? = null): Flow<List<MaintenanceSchedule>>
    fun observeScheduleById(scheduleId: String): Flow<MaintenanceSchedule?>
    suspend fun getScheduleById(scheduleId: String): MaintenanceSchedule?
    fun observeLogsBySchedule(scheduleId: String): Flow<List<MaintenanceLog>>
    fun observeLogsByVehicle(vehicleId: String): Flow<List<MaintenanceLog>>
    fun observeLogsByVehicleOrAll(vehicleId: String?): Flow<List<MaintenanceLog>>

    suspend fun applyTemplatesForVehicle(vehicle: Vehicle): AppResult<Int>
    suspend fun saveSchedule(schedule: MaintenanceSchedule): AppResult<MaintenanceSchedule>
    suspend fun deleteSchedule(scheduleId: String): AppResult<Unit>
    suspend fun toggleReminder(scheduleId: String, enabled: Boolean): AppResult<Unit>

    suspend fun markComponentReplaced(
        vehicle: Vehicle,
        schedule: MaintenanceSchedule,
        performedDate: LocalDate,
        odometerKm: Double,
        cost: Double,
        conditionResult: ConditionStatus?,
        notes: String?
    ): AppResult<MaintenanceLog>
}
