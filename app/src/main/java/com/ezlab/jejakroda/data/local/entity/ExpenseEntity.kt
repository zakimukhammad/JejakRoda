package com.ezlab.jejakroda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import java.time.LocalDate

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExpenseCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ServiceRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["service_record_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = VehicleDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["document_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = FuelLogEntity::class,
            parentColumns = ["id"],
            childColumns = ["fuel_log_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehicle_id", "expense_date"], name = "idx_expenses_vehicle_date"),
        Index(value = ["category_id", "expense_date"], name = "idx_expenses_category_date"),
        Index(value = ["service_record_id"], unique = true, name = "idx_expenses_service_unique"),
        Index(value = ["document_id"], name = "idx_expenses_document_id"),
        Index(value = ["fuel_log_id"], unique = true, name = "idx_expenses_fuel_unique")
    ]
)
data class ExpenseEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: String,
    @ColumnInfo(name = "category_id")
    val categoryId: String,
    @ColumnInfo(name = "source_type")
    val sourceType: ExpenseSourceType,
    @ColumnInfo(name = "service_record_id")
    val serviceRecordId: String?,
    @ColumnInfo(name = "document_id")
    val documentId: String? = null,
    @ColumnInfo(name = "fuel_log_id")
    val fuelLogId: String? = null,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "amount")
    val amount: Double,
    @ColumnInfo(name = "expense_date")
    val expenseDate: LocalDate,
    @ColumnInfo(name = "notes")
    val notes: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
