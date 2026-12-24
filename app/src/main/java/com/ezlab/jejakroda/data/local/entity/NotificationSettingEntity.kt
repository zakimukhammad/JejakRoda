package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notification_settings",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehicle_id"], unique = true, name = "idx_notif_settings_vehicle")
    ]
)
data class NotificationSettingEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String?,
    @ColumnInfo(name = "enable_approaching")
    val enableApproaching: Boolean = true,
    @ColumnInfo(name = "enable_due_overdue")
    val enableDueOverdue: Boolean = true,
    @ColumnInfo(name = "enable_document_expiry")
    val enableDocumentExpiry: Boolean = true,
    @ColumnInfo(name = "enable_odometer_reminder")
    val enableOdometerReminder: Boolean = true,
    @ColumnInfo(name = "odometer_reminder_interval_days")
    val odometerReminderIntervalDays: Int = 14,
    @ColumnInfo(name = "enable_inspection_reminder")
    val enableInspectionReminder: Boolean = true,
    @ColumnInfo(name = "inspection_reminder_interval_days")
    val inspectionReminderIntervalDays: Int = 30,
    @ColumnInfo(name = "preferred_hour")
    val preferredHour: Int = 8,
    @ColumnInfo(name = "preferred_minute")
    val preferredMinute: Int = 0,
    @ColumnInfo(name = "overdue_repeat_days")
    val overdueRepeatDays: Int = 7,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L
)
