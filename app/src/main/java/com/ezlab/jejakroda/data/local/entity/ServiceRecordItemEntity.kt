package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.ServiceItemType

@Entity(
    tableName = "service_record_items",
    foreignKeys = [
        ForeignKey(
            entity = ServiceRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["service_record_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["service_record_id"], name = "idx_service_items_record"),
        Index(value = ["component_id"], name = "idx_service_items_component"),
        Index(value = ["schedule_id"], name = "idx_service_items_schedule")
    ]
)
data class ServiceRecordItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "service_record_id")
    val serviceRecordId: String,
    @ColumnInfo(name = "item_type")
    val itemType: ServiceItemType,
    @ColumnInfo(name = "component_id")
    val componentId: String?,
    @ColumnInfo(name = "schedule_id")
    val scheduleId: String?,
    @ColumnInfo(name = "item_name_snapshot")
    val itemNameSnapshot: String,
    @ColumnInfo(name = "quantity")
    val quantity: Double = 1.0,
    @ColumnInfo(name = "unit_cost")
    val unitCost: Double = 0.0,
    @ColumnInfo(name = "subtotal_cost")
    val subtotalCost: Double = 0.0,
    @ColumnInfo(name = "did_reset_schedule")
    val didResetSchedule: Boolean = false,
    @ColumnInfo(name = "notes")
    val notes: String?
)
