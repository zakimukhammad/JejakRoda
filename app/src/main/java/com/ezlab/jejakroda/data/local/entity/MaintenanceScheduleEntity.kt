package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import java.time.LocalDate

@Entity(
    tableName = "maintenance_schedules",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MaintenanceComponentEntity::class,
            parentColumns = ["id"],
            childColumns = ["component_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["vehicle_id", "is_active"], name = "idx_schedule_vehicle_active"),
        Index(value = ["component_id"], name = "idx_schedule_component")
    ]
)
data class MaintenanceScheduleEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "component_id")
    val componentId: String?,
    @ColumnInfo(name = "custom_name")
    val customName: String,
    @ColumnInfo(name = "tracking_mode")
    val trackingMode: MaintenanceTrackingMode,
    @ColumnInfo(name = "interval_km")
    val intervalKm: Double?,
    @ColumnInfo(name = "interval_months")
    val intervalMonths: Int?,
    @ColumnInfo(name = "interval_days")
    val intervalDays: Int?,
    @ColumnInfo(name = "last_done_odometer_km")
    val lastDoneOdometerKm: Double?,
    @ColumnInfo(name = "last_done_cumulative_km")
    val lastDoneCumulativeKm: Double?,
    @ColumnInfo(name = "last_done_date")
    val lastDoneDate: LocalDate?,
    @ColumnInfo(name = "last_condition_status")
    val lastConditionStatus: ConditionStatus?,
    @ColumnInfo(name = "warning_threshold_percent")
    val warningThresholdPercent: Double?,
    @ColumnInfo(name = "reminder_before_km")
    val reminderBeforeKm: Double?,
    @ColumnInfo(name = "reminder_before_days")
    val reminderBeforeDays: Int?,
    @ColumnInfo(name = "is_reminder_enabled")
    val isReminderEnabled: Boolean = true,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
    @ColumnInfo(name = "notes")
    val notes: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
