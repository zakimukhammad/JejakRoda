package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.ComponentCategory
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import com.ezlab.jejakroda.domain.model.VehicleType

@Entity(
    tableName = "maintenance_components",
    indices = [
        Index(value = ["applicable_vehicle_type", "is_active"], name = "idx_components_vehicle_type")
    ]
)
data class MaintenanceComponentEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "category")
    val category: ComponentCategory,
    @ColumnInfo(name = "applicable_vehicle_type")
    val applicableVehicleType: VehicleType?,
    @ColumnInfo(name = "default_tracking_mode")
    val defaultTrackingMode: MaintenanceTrackingMode,
    @ColumnInfo(name = "default_interval_km")
    val defaultIntervalKm: Double?,
    @ColumnInfo(name = "default_interval_months")
    val defaultIntervalMonths: Int?,
    @ColumnInfo(name = "default_interval_days")
    val defaultIntervalDays: Int?,
    @ColumnInfo(name = "description")
    val description: String?,
    @ColumnInfo(name = "is_system_template")
    val isSystemTemplate: Boolean = false,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = 0L,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L
)
