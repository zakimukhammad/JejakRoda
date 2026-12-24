package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.ServiceType
import java.time.LocalDate

@Entity(
    tableName = "service_records",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehicle_id", "service_date"], name = "idx_service_vehicle_date"),
        Index(value = ["service_type"], name = "idx_service_type"),
        Index(value = ["workshop_name"], name = "idx_service_workshop")
    ]
)
data class ServiceRecordEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "service_date")
    val serviceDate: LocalDate,
    @ColumnInfo(name = "odometer_km")
    val odometerKm: Double,
    @ColumnInfo(name = "cumulative_distance_km")
    val cumulativeDistanceKm: Double,
    @ColumnInfo(name = "service_type")
    val serviceType: ServiceType,
    @ColumnInfo(name = "workshop_name")
    val workshopName: String?,
    @ColumnInfo(name = "parts_cost")
    val partsCost: Double = 0.0,
    @ColumnInfo(name = "labor_cost")
    val laborCost: Double = 0.0,
    @ColumnInfo(name = "total_cost")
    val totalCost: Double = 0.0,
    @ColumnInfo(name = "notes")
    val notes: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
