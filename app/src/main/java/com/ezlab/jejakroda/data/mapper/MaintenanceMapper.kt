package com.ezlab.jejakroda.data.mapper

import com.ezlab.jejakroda.data.local.entity.MaintenanceComponentEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceLogEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceScheduleEntity
import com.ezlab.jejakroda.domain.model.MaintenanceComponent
import com.ezlab.jejakroda.domain.model.MaintenanceLog
import com.ezlab.jejakroda.domain.model.MaintenanceSchedule

fun MaintenanceComponentEntity.toDomain() = MaintenanceComponent(
    id = id,
    name = name,
    category = category,
    applicableVehicleType = applicableVehicleType,
    defaultTrackingMode = defaultTrackingMode,
    defaultIntervalKm = defaultIntervalKm,
    defaultIntervalMonths = defaultIntervalMonths,
    defaultIntervalDays = defaultIntervalDays,
    description = description,
    isSystemTemplate = isSystemTemplate,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MaintenanceComponent.toEntity() = MaintenanceComponentEntity(
    id = id,
    name = name,
    category = category,
    applicableVehicleType = applicableVehicleType,
    defaultTrackingMode = defaultTrackingMode,
    defaultIntervalKm = defaultIntervalKm,
    defaultIntervalMonths = defaultIntervalMonths,
    defaultIntervalDays = defaultIntervalDays,
    description = description,
    isSystemTemplate = isSystemTemplate,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MaintenanceScheduleEntity.toDomain() = MaintenanceSchedule(
    id = id,
    vehicleId = vehicleId,
    componentId = componentId,
    customName = customName,
    trackingMode = trackingMode,
    intervalKm = intervalKm,
    intervalMonths = intervalMonths,
    intervalDays = intervalDays,
    lastDoneOdometerKm = lastDoneOdometerKm,
    lastDoneCumulativeKm = lastDoneCumulativeKm,
    lastDoneDate = lastDoneDate,
    lastConditionStatus = lastConditionStatus,
    warningThresholdPercent = warningThresholdPercent,
    reminderBeforeKm = reminderBeforeKm,
    reminderBeforeDays = reminderBeforeDays,
    isReminderEnabled = isReminderEnabled,
    isActive = isActive,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MaintenanceSchedule.toEntity() = MaintenanceScheduleEntity(
    id = id,
    vehicleId = vehicleId,
    componentId = componentId,
    customName = customName,
    trackingMode = trackingMode,
    intervalKm = intervalKm,
    intervalMonths = intervalMonths,
    intervalDays = intervalDays,
    lastDoneOdometerKm = lastDoneOdometerKm,
    lastDoneCumulativeKm = lastDoneCumulativeKm,
    lastDoneDate = lastDoneDate,
    lastConditionStatus = lastConditionStatus,
    warningThresholdPercent = warningThresholdPercent,
    reminderBeforeKm = reminderBeforeKm,
    reminderBeforeDays = reminderBeforeDays,
    isReminderEnabled = isReminderEnabled,
    isActive = isActive,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MaintenanceLogEntity.toDomain() = MaintenanceLog(
    id = id,
    vehicleId = vehicleId,
    scheduleId = scheduleId,
    componentId = componentId,
    serviceRecordId = serviceRecordId,
    componentNameSnapshot = componentNameSnapshot,
    actionType = actionType,
    performedDate = performedDate,
    odometerKm = odometerKm,
    cumulativeDistanceKm = cumulativeDistanceKm,
    cost = cost,
    conditionResult = conditionResult,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MaintenanceLog.toEntity() = MaintenanceLogEntity(
    id = id,
    vehicleId = vehicleId,
    scheduleId = scheduleId,
    componentId = componentId,
    serviceRecordId = serviceRecordId,
    componentNameSnapshot = componentNameSnapshot,
    actionType = actionType,
    performedDate = performedDate,
    odometerKm = odometerKm,
    cumulativeDistanceKm = cumulativeDistanceKm,
    cost = cost,
    conditionResult = conditionResult,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)
