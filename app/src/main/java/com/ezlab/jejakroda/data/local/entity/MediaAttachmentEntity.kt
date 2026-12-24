package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.MediaOwnerType

@Entity(
    tableName = "media_attachments",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["owner_type", "owner_id"], name = "idx_media_owner"),
        Index(value = ["vehicle_id"], name = "idx_media_vehicle")
    ]
)
data class MediaAttachmentEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "owner_type")
    val ownerType: MediaOwnerType,
    @ColumnInfo(name = "owner_id")
    val ownerId: String,
    @ColumnInfo(name = "relative_path")
    val relativePath: String,
    @ColumnInfo(name = "mime_type")
    val mimeType: String,
    @ColumnInfo(name = "file_size_bytes")
    val fileSizeBytes: Long,
    @ColumnInfo(name = "sha256_hash")
    val sha256Hash: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
