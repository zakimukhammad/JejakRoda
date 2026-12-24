package com.ezlab.jejakroda.data.mapper

import com.ezlab.jejakroda.data.local.entity.NotificationDispatchLogEntity
import com.ezlab.jejakroda.data.local.entity.NotificationSettingEntity
import com.ezlab.jejakroda.domain.model.NotificationDispatchLog
import com.ezlab.jejakroda.domain.model.NotificationSetting

fun NotificationSettingEntity.toDomain() = NotificationSetting(
    id = id,
    vehicleId = vehicleId,
    enableApproaching = enableApproaching,
    enableDueOverdue = enableDueOverdue,
    enableDocumentExpiry = enableDocumentExpiry,
    enableOdometerReminder = enableOdometerReminder,
    odometerReminderIntervalDays = odometerReminderIntervalDays,
    enableInspectionReminder = enableInspectionReminder,
    inspectionReminderIntervalDays = inspectionReminderIntervalDays,
    preferredHour = preferredHour,
    preferredMinute = preferredMinute,
    overdueRepeatDays = overdueRepeatDays,
    updatedAt = updatedAt
)

fun NotificationSetting.toEntity() = NotificationSettingEntity(
    id = id,
    vehicleId = vehicleId,
    enableApproaching = enableApproaching,
    enableDueOverdue = enableDueOverdue,
    enableDocumentExpiry = enableDocumentExpiry,
    enableOdometerReminder = enableOdometerReminder,
    odometerReminderIntervalDays = odometerReminderIntervalDays,
    enableInspectionReminder = enableInspectionReminder,
    inspectionReminderIntervalDays = inspectionReminderIntervalDays,
    preferredHour = preferredHour,
    preferredMinute = preferredMinute,
    overdueRepeatDays = overdueRepeatDays,
    updatedAt = updatedAt
)

fun NotificationDispatchLogEntity.toDomain() = NotificationDispatchLog(
    dedupKey = dedupKey,
    vehicleId = vehicleId,
    notificationType = notificationType,
    targetId = targetId,
    lastNotifiedStatus = lastNotifiedStatus,
    lastDispatchedAt = lastDispatchedAt,
    snoozedUntil = snoozedUntil,
    notificationId = notificationId
)

fun NotificationDispatchLog.toEntity() = NotificationDispatchLogEntity(
    dedupKey = dedupKey,
    vehicleId = vehicleId,
    notificationType = notificationType,
    targetId = targetId,
    lastNotifiedStatus = lastNotifiedStatus,
    lastDispatchedAt = lastDispatchedAt,
    snoozedUntil = snoozedUntil,
    notificationId = notificationId
)
