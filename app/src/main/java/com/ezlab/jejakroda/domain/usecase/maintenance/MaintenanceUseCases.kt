package com.ezlab.jejakroda.domain.usecase.maintenance

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.maintenance.MaintenanceCalculationEngine
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.EvaluatedMaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceComponent
import com.ezlab.jejakroda.domain.model.MaintenanceLog
import com.ezlab.jejakroda.domain.model.MaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import com.ezlab.jejakroda.domain.model.VehicleType
import com.ezlab.jejakroda.domain.repository.MaintenanceRepository
import com.ezlab.jejakroda.domain.repository.PreferencesRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.util.UUID

data class ScheduleDetailSnapshot(
    val evaluated: EvaluatedMaintenanceSchedule?,
    val historyLogs: List<MaintenanceLog>
)

class ObserveEvaluatedMaintenanceUseCase(
    private val vehicleRepository: VehicleRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val preferencesRepository: PreferencesRepository,
    private val engine: MaintenanceCalculationEngine,
    private val dateTimeProvider: DateTimeProvider
) {
    operator fun invoke(vehicleId: String? = null): Flow<List<EvaluatedMaintenanceSchedule>> {
        return combine(
            vehicleRepository.observeVehicles(includeArchived = false),
            maintenanceRepository.observeSchedules(vehicleId),
            preferencesRepository.observePreferences()
        ) { vehicles, schedules, prefs ->
            val vehiclesById = vehicles.associateBy { it.id }
            val today = dateTimeProvider.today()

            schedules.mapNotNull { schedule ->
                val vehicle = vehiclesById[schedule.vehicleId] ?: return@mapNotNull null
                val evaluation = engine.evaluateSchedule(
                    vehicle = vehicle,
                    schedule = schedule,
                    today = today,
                    preferences = prefs
                )
                EvaluatedMaintenanceSchedule(
                    schedule = schedule,
                    vehicle = vehicle,
                    evaluation = evaluation
                )
            }.sortedWith(
                compareByDescending<EvaluatedMaintenanceSchedule> { it.evaluation.status.severityRank }
                    .thenByDescending { it.evaluation.rawOverallProgress }
                    .thenBy { it.schedule.customName }
            )
        }
    }
}

class ObserveScheduleDetailUseCase(
    private val vehicleRepository: VehicleRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val preferencesRepository: PreferencesRepository,
    private val engine: MaintenanceCalculationEngine,
    private val dateTimeProvider: DateTimeProvider
) {
    operator fun invoke(scheduleId: String): Flow<ScheduleDetailSnapshot> {
        return combine(
            maintenanceRepository.observeScheduleById(scheduleId),
            vehicleRepository.observeVehicles(includeArchived = true),
            maintenanceRepository.observeLogsBySchedule(scheduleId),
            preferencesRepository.observePreferences()
        ) { schedule, vehicles, logs, prefs ->
            val vehicle = schedule?.let { s -> vehicles.firstOrNull { it.id == s.vehicleId } }
            val evaluated = if (schedule != null && vehicle != null) {
                EvaluatedMaintenanceSchedule(
                    schedule = schedule,
                    vehicle = vehicle,
                    evaluation = engine.evaluateSchedule(vehicle, schedule, dateTimeProvider.today(), prefs)
                )
            } else null

            ScheduleDetailSnapshot(
                evaluated = evaluated,
                historyLogs = logs
            )
        }
    }
}

class ObserveMaintenanceComponentsUseCase(
    private val maintenanceRepository: MaintenanceRepository
) {
    operator fun invoke(vehicleType: VehicleType? = null): Flow<List<MaintenanceComponent>> =
        maintenanceRepository.observeComponents(vehicleType)
}

class ApplyVehicleTemplatesUseCase(
    private val vehicleRepository: VehicleRepository,
    private val maintenanceRepository: MaintenanceRepository
) {
    suspend operator fun invoke(vehicleId: String): AppResult<Int> {
        val vehicle = vehicleRepository.getVehicleById(vehicleId)
            ?: return AppResult.Error(AppError.NotFound("Vehicle", vehicleId))
        return maintenanceRepository.applyTemplatesForVehicle(vehicle)
    }
}

class SaveMaintenanceScheduleUseCase(
    private val vehicleRepository: VehicleRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(
        existingScheduleId: String?,
        vehicleId: String,
        componentId: String?,
        customName: String,
        trackingMode: MaintenanceTrackingMode,
        intervalKm: Double?,
        intervalMonths: Int?,
        intervalDays: Int?,
        lastDoneOdometerKm: Double?,
        lastDoneDate: LocalDate?,
        warningPercent: Double?,
        reminderBeforeKm: Double?,
        reminderBeforeDays: Int?,
        isReminderEnabled: Boolean,
        notes: String?
    ): AppResult<MaintenanceSchedule> {
        val trimmedName = customName.trim()
        if (trimmedName.isEmpty()) {
            return AppResult.Error(AppError.Validation("name", "Nama komponen wajib diisi."))
        }
        val vehicle = vehicleRepository.getVehicleById(vehicleId)
            ?: return AppResult.Error(AppError.NotFound("Vehicle", vehicleId))

        // Validasi interval sesuai mode
        if ((trackingMode == MaintenanceTrackingMode.KM_ONLY || trackingMode == MaintenanceTrackingMode.KM_AND_TIME) &&
            (intervalKm == null || intervalKm <= 0.0)
        ) {
            return AppResult.Error(AppError.Validation("intervalKm", "Interval kilometer harus lebih dari 0."))
        }
        if ((trackingMode == MaintenanceTrackingMode.TIME_ONLY || trackingMode == MaintenanceTrackingMode.KM_AND_TIME) &&
            ((intervalMonths ?: 0) <= 0 && (intervalDays ?: 0) <= 0)
        ) {
            return AppResult.Error(AppError.Validation("intervalTime", "Interval waktu (bulan atau hari) harus lebih dari 0."))
        }

        val existing = existingScheduleId?.let { maintenanceRepository.getScheduleById(it) }
        val now = dateTimeProvider.nowMillis()
        val effectiveLastOdo = lastDoneOdometerKm ?: existing?.lastDoneOdometerKm ?: vehicle.currentOdometerKm
        val effectiveLastCumulative = if (existing != null && lastDoneOdometerKm == existing.lastDoneOdometerKm) {
            existing.lastDoneCumulativeKm ?: vehicle.currentCumulativeKm
        } else {
            // Sesuaikan terhadap selisih panel saat ini agar kompatibel dengan cumulative
            val diffFromCurrent = vehicle.currentOdometerKm - effectiveLastOdo
            (vehicle.currentCumulativeKm - diffFromCurrent).coerceAtLeast(0.0)
        }

        val schedule = MaintenanceSchedule(
            id = existing?.id ?: UUID.randomUUID().toString(),
            vehicleId = vehicleId,
            componentId = componentId ?: existing?.componentId,
            customName = trimmedName,
            trackingMode = trackingMode,
            intervalKm = if (trackingMode == MaintenanceTrackingMode.KM_ONLY || trackingMode == MaintenanceTrackingMode.KM_AND_TIME) intervalKm else null,
            intervalMonths = if (trackingMode != MaintenanceTrackingMode.KM_ONLY) intervalMonths?.takeIf { it > 0 } else null,
            intervalDays = if (trackingMode != MaintenanceTrackingMode.KM_ONLY) intervalDays?.takeIf { it > 0 } else null,
            lastDoneOdometerKm = effectiveLastOdo,
            lastDoneCumulativeKm = effectiveLastCumulative,
            lastDoneDate = lastDoneDate ?: existing?.lastDoneDate ?: dateTimeProvider.today(),
            lastConditionStatus = existing?.lastConditionStatus ?: ConditionStatus.GOOD,
            warningThresholdPercent = warningPercent,
            reminderBeforeKm = reminderBeforeKm,
            reminderBeforeDays = reminderBeforeDays,
            isReminderEnabled = isReminderEnabled,
            isActive = true,
            notes = notes?.trim()?.ifBlank { null },
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )

        return maintenanceRepository.saveSchedule(schedule)
    }
}

class MarkComponentReplacedUseCase(
    private val vehicleRepository: VehicleRepository,
    private val maintenanceRepository: MaintenanceRepository
) {
    suspend operator fun invoke(
        vehicleId: String,
        scheduleId: String,
        performedDate: LocalDate,
        odometerKm: Double,
        cost: Double = 0.0,
        conditionResult: ConditionStatus? = ConditionStatus.GOOD,
        notes: String? = null
    ): AppResult<MaintenanceLog> {
        if (odometerKm < 0.0) {
            return AppResult.Error(AppError.Validation("odometer", "Kilometer tidak boleh negatif."))
        }
        if (cost < 0.0) {
            return AppResult.Error(AppError.Validation("cost", "Biaya tidak boleh negatif."))
        }
        val vehicle = vehicleRepository.getVehicleById(vehicleId)
            ?: return AppResult.Error(AppError.NotFound("Vehicle", vehicleId))
        val schedule = maintenanceRepository.getScheduleById(scheduleId)
            ?: return AppResult.Error(AppError.NotFound("MaintenanceSchedule", scheduleId))

        return maintenanceRepository.markComponentReplaced(
            vehicle = vehicle,
            schedule = schedule,
            performedDate = performedDate,
            odometerKm = odometerKm,
            cost = cost,
            conditionResult = conditionResult,
            notes = notes?.trim()?.ifBlank { null }
        )
    }
}

class DeleteMaintenanceScheduleUseCase(
    private val maintenanceRepository: MaintenanceRepository
) {
    suspend operator fun invoke(scheduleId: String): AppResult<Unit> =
        maintenanceRepository.deleteSchedule(scheduleId)
}

class ToggleScheduleReminderUseCase(
    private val maintenanceRepository: MaintenanceRepository
) {
    suspend operator fun invoke(scheduleId: String, enabled: Boolean): AppResult<Unit> =
        maintenanceRepository.toggleReminder(scheduleId, enabled)
}
