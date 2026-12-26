package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.DocumentType
import java.time.LocalDate

@Entity(
    tableName = "vehicle_documents",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehicle_id", "expiry_date"], name = "idx_documents_vehicle_expiry")
    ]
)
data class VehicleDocumentEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "document_type")
    val documentType: DocumentType,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "document_number")
    val documentNumber: String?,
    @ColumnInfo(name = "issue_date")
    val issueDate: LocalDate?,
    @ColumnInfo(name = "expiry_date")
    val expiryDate: LocalDate,
    @ColumnInfo(name = "reminder_days_before")
    val reminderDaysBefore: Int = 30,
    @ColumnInfo(name = "is_reminder_enabled")
    val isReminderEnabled: Boolean = true,
    @ColumnInfo(name = "estimated_cost")
    val estimatedCost: Double?,
    @ColumnInfo(name = "notes")
    val notes: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
