package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "fuel_logs",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehicle_id", "recorded_at"], name = "idx_fuel_vehicle_time")
    ]
)
data class FuelLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "refuel_date")
    val refuelDate: LocalDate,
    @ColumnInfo(name = "recorded_at")
    val recordedAt: Long,
    @ColumnInfo(name = "odometer_km")
    val odometerKm: Double,
    @ColumnInfo(name = "cumulative_distance_km")
    val cumulativeDistanceKm: Double,
    @ColumnInfo(name = "volume_liters")
    val volumeLiters: Double,
    @ColumnInfo(name = "price_per_liter")
    val pricePerLiter: Double,
    @ColumnInfo(name = "total_cost")
    val totalCost: Double,
    @ColumnInfo(name = "fuel_type")
    val fuelType: String,
    @ColumnInfo(name = "is_full_tank")
    val isFullTank: Boolean = true,
    @ColumnInfo(name = "is_missed_previous")
    val isMissedPrevious: Boolean = false,
    @ColumnInfo(name = "calculated_km_per_liter")
    val calculatedKmPerLiter: Double?,
    @ColumnInfo(name = "calculated_cost_per_km")
    val calculatedCostPerKm: Double?,
    @ColumnInfo(name = "notes")
    val notes: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
