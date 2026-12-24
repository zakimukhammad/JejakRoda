package com.ezlab.jejakroda.domain.model

enum class NotificationType {
    MAINTENANCE,
    DOCUMENT,
    ODOMETER_HABIT,
    INSPECTION_HABIT
}

enum class NotificationChannelCategory {
    URGENT,
    REMINDER,
    DOCUMENT,
    HABIT
}

data class NotificationSetting(
    val id: String = GLOBAL_DEFAULT_ID,
    val vehicleId: String? = null,
    val enableApproaching: Boolean = true,
    val enableDueOverdue: Boolean = true,
    val enableDocumentExpiry: Boolean = true,
    val enableOdometerReminder: Boolean = true,
    val odometerReminderIntervalDays: Int = 14,
    val enableInspectionReminder: Boolean = true,
    val inspectionReminderIntervalDays: Int = 30,
    val preferredHour: Int = 8,
    val preferredMinute: Int = 0,
    val overdueRepeatDays: Int = 7,
    val updatedAt: Long = 0L
) {
    companion object {
        const val GLOBAL_DEFAULT_ID = "GLOBAL_DEFAULT"
    }
}

data class NotificationDispatchLog(
    val dedupKey: String,
    val vehicleId: String,
    val notificationType: NotificationType,
    val targetId: String,
    val lastNotifiedStatus: String,
    val lastDispatchedAt: Long,
    val snoozedUntil: Long? = null,
    val notificationId: Int
)

data class NotificationCandidate(
    val dedupKey: String,
    val vehicleId: String,
    val targetId: String,
    val notificationId: Int,
    val type: NotificationType,
    val channel: NotificationChannelCategory,
    val statusName: String,
    val title: String,
    val body: String,
    val deepLinkUri: String
)
