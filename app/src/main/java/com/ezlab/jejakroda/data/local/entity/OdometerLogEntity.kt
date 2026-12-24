package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import java.time.LocalDate

@Entity(
    tableName = "odometer_logs",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehicle_id", "recorded_at"], name = "idx_odometer_vehicle_time"),
        Index(value = ["vehicle_id", "recorded_date"], name = "idx_odometer_vehicle_date")
    ]
)
data class OdometerLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "odometer_km")
    val odometerKm: Double,
    @ColumnInfo(name = "cumulative_distance_km")
    val cumulativeDistanceKm: Double,
    @ColumnInfo(name = "delta_km")
    val deltaKm: Double = 0.0,
    @ColumnInfo(name = "entry_type")
    val entryType: OdometerEntryType,
    @ColumnInfo(name = "previous_panel_km")
    val previousPanelKm: Double? = null,
    @ColumnInfo(name = "recorded_date")
    val recordedDate: LocalDate,
    @ColumnInfo(name = "recorded_at")
    val recordedAt: Long,
    @ColumnInfo(name = "notes")
    val notes: String? = null,
    @ColumnInfo(name = "photo_attachment_id")
    val photoAttachmentId: String? = null,
    @ColumnInfo(name = "source_reference_id")
    val sourceReferenceId: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
