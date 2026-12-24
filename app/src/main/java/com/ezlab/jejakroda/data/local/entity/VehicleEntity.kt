package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.VehicleType
import java.time.LocalDate

@Entity(
    tableName = "vehicles",
    indices = [
        Index(
            value = ["is_archived", "is_primary", "name"],
            name = "idx_vehicles_primary_archived"
        )
    ]
)
data class VehicleEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "vehicle_type")
    val vehicleType: VehicleType,
    @ColumnInfo(name = "brand")
    val brand: String,
    @ColumnInfo(name = "model")
    val model: String,
    @ColumnInfo(name = "manufacture_year")
    val manufactureYear: Int,
    @ColumnInfo(name = "license_plate")
    val licensePlate: String?,
    @ColumnInfo(name = "vin_number")
    val vinNumber: String?,
    @ColumnInfo(name = "engine_number")
    val engineNumber: String?,
    @ColumnInfo(name = "photo_attachment_id")
    val photoAttachmentId: String?,
    @ColumnInfo(name = "purchase_date")
    val purchaseDate: LocalDate?,
    @ColumnInfo(name = "initial_odometer_km")
    val initialOdometerKm: Double,
    @ColumnInfo(name = "current_odometer_km")
    val currentOdometerKm: Double,
    @ColumnInfo(name = "current_cumulative_km")
    val currentCumulativeKm: Double,
    @ColumnInfo(name = "is_primary")
    val isPrimary: Boolean = false,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false,
    @ColumnInfo(name = "notes")
    val notes: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
