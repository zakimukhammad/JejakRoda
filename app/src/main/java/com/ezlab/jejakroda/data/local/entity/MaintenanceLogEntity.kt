package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.MaintenanceActionType
import java.time.LocalDate

@Entity(
    tableName = "maintenance_logs",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MaintenanceScheduleEntity::class,
            parentColumns = ["id"],
            childColumns = ["schedule_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = MaintenanceComponentEntity::class,
            parentColumns = ["id"],
            childColumns = ["component_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ServiceRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["service_record_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["vehicle_id", "performed_date"], name = "idx_mlogs_vehicle_date"),
        Index(value = ["schedule_id", "performed_date"], name = "idx_mlogs_schedule"),
        Index(value = ["component_id"], name = "idx_mlogs_component"),
        Index(value = ["service_record_id"], name = "idx_mlogs_service")
    ]
)
data class MaintenanceLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "schedule_id")
    val scheduleId: String?,
    @ColumnInfo(name = "component_id")
    val componentId: String?,
    @ColumnInfo(name = "service_record_id")
    val serviceRecordId: String?,
    @ColumnInfo(name = "component_name_snapshot")
    val componentNameSnapshot: String,
    @ColumnInfo(name = "action_type")
    val actionType: MaintenanceActionType,
    @ColumnInfo(name = "performed_date")
    val performedDate: LocalDate,
    @ColumnInfo(name = "odometer_km")
    val odometerKm: Double,
    @ColumnInfo(name = "cumulative_distance_km")
    val cumulativeDistanceKm: Double,
    @ColumnInfo(name = "cost")
    val cost: Double = 0.0,
    @ColumnInfo(name = "condition_result")
    val conditionResult: ConditionStatus?,
    @ColumnInfo(name = "notes")
    val notes: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
