package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.ChecklistType
import com.ezlab.jejakroda.domain.model.ConditionStatus
import java.time.LocalDate

@Entity(
    tableName = "vehicle_checklists",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehicle_id", "checked_date"], name = "idx_checklists_vehicle_date")
    ]
)
data class VehicleChecklistEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "checklist_type")
    val checklistType: ChecklistType,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "checked_date")
    val checkedDate: LocalDate,
    @ColumnInfo(name = "odometer_km")
    val odometerKm: Double?,
    @ColumnInfo(name = "good_count")
    val goodCount: Int = 0,
    @ColumnInfo(name = "needs_check_count")
    val needsCheckCount: Int = 0,
    @ColumnInfo(name = "needs_repair_count")
    val needsRepairCount: Int = 0,
    @ColumnInfo(name = "notes")
    val notes: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)

@Entity(
    tableName = "checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = VehicleChecklistEntity::class,
            parentColumns = ["id"],
            childColumns = ["checklist_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["checklist_id", "sort_order"], name = "idx_checklist_items_parent")
    ]
)
data class ChecklistItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "checklist_id")
    val checklistId: String,
    @ColumnInfo(name = "item_name")
    val itemName: String,
    @ColumnInfo(name = "condition_status")
    val conditionStatus: ConditionStatus,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "notes")
    val notes: String?
)
