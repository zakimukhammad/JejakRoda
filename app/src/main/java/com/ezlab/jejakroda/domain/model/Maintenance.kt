package com.ezlab.jejakroda.domain.model

import java.time.LocalDate

enum class ComponentCategory {
    ENGINE,
    FLUIDS,
    BRAKES,
    TIRES,
    DRIVETRAIN,
    ELECTRICAL,
    SUSPENSION,
    BODY_GENERAL
}

enum class MaintenanceActionType {
    REPLACED,
    INSPECTED,
    SERVICED,
    ADJUSTED
}

data class MaintenanceComponent(
    val id: String,
    val name: String,
    val category: ComponentCategory,
    val applicableVehicleType: VehicleType?, // null = ALL
    val defaultTrackingMode: MaintenanceTrackingMode,
    val defaultIntervalKm: Double? = null,
    val defaultIntervalMonths: Int? = null,
    val defaultIntervalDays: Int? = null,
    val description: String? = null,
    val isSystemTemplate: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class MaintenanceSchedule(
    val id: String,
    val vehicleId: String,
    val componentId: String? = null,
    val customName: String,
    val trackingMode: MaintenanceTrackingMode,
    val intervalKm: Double? = null,
    val intervalMonths: Int? = null,
    val intervalDays: Int? = null,
    val lastDoneOdometerKm: Double? = null,
    val lastDoneCumulativeKm: Double? = null,
    val lastDoneDate: LocalDate? = null,
    val lastConditionStatus: ConditionStatus? = null,
    val warningThresholdPercent: Double? = null,
    val reminderBeforeKm: Double? = null,
    val reminderBeforeDays: Int? = null,
    val isReminderEnabled: Boolean = true,
    val isActive: Boolean = true,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

data class MaintenanceLog(
    val id: String,
    val vehicleId: String,
    val scheduleId: String? = null,
    val componentId: String? = null,
    val serviceRecordId: String? = null,
    val componentNameSnapshot: String,
    val actionType: MaintenanceActionType,
    val performedDate: LocalDate,
    val odometerKm: Double,
    val cumulativeDistanceKm: Double,
    val cost: Double = 0.0,
    val conditionResult: ConditionStatus? = null,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

data class ReminderThresholdConfig(
    val warningPercent: Double = 0.85,
    val reminderBeforeKm: Double = 500.0,
    val reminderBeforeDays: Int = 14,
    val dueGraceKm: Double = 100.0,
    val dueGraceDays: Int = 0
)

data class MaintenanceCalculationInput(
    val vehicleType: VehicleType,
    val currentOdometerKm: Double,
    val currentCumulativeKm: Double,
    val trackingMode: MaintenanceTrackingMode,
    val lastDoneOdometerKm: Double?,
    val lastDoneCumulativeKm: Double?,
    val lastDoneDate: LocalDate?,
    val lastConditionStatus: ConditionStatus?,
    val intervalKm: Double?,
    val intervalMonths: Int?,
    val intervalDays: Int?,
    val today: LocalDate,
    val thresholds: ReminderThresholdConfig
)

data class MaintenanceEvaluationResult(
    val status: MaintenanceStatus,
    val triggerSource: TriggerSource,
    val overallProgress: Float,
    val rawOverallProgress: Double,
    val targetOdometerKm: Double?,
    val targetCumulativeKm: Double?,
    val distanceSinceLastKm: Double?,
    val remainingKm: Double?,
    val kmProgress: Double?,
    val kmStatus: MaintenanceStatus?,
    val targetDate: LocalDate?,
    val elapsedDays: Long?,
    val remainingDays: Long?,
    val timeProgress: Double?,
    val timeStatus: MaintenanceStatus?,
    val hasOdometerAnomaly: Boolean = false
)

data class EvaluatedMaintenanceSchedule(
    val schedule: MaintenanceSchedule,
    val vehicle: Vehicle,
    val evaluation: MaintenanceEvaluationResult
)
