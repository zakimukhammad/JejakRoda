package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.NotificationType

@Entity(
    tableName = "notification_dispatch_logs",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehicle_id", "target_id"], name = "idx_dispatch_vehicle_target")
    ]
)
data class NotificationDispatchLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "dedup_key")
    val dedupKey: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "notification_type")
    val notificationType: NotificationType,
    @ColumnInfo(name = "target_id")
    val targetId: String,
    @ColumnInfo(name = "last_notified_status")
    val lastNotifiedStatus: String,
    @ColumnInfo(name = "last_dispatched_at")
    val lastDispatchedAt: Long,
    @ColumnInfo(name = "snoozed_until")
    val snoozedUntil: Long?,
    @ColumnInfo(name = "notification_id")
    val notificationId: Int
)
