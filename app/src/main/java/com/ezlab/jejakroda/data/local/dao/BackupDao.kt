package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezlab.jejakroda.data.local.entity.ChecklistItemEntity
import com.ezlab.jejakroda.data.local.entity.ExpenseCategoryEntity
import com.ezlab.jejakroda.data.local.entity.ExpenseEntity
import com.ezlab.jejakroda.data.local.entity.FuelLogEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceComponentEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceLogEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceScheduleEntity
import com.ezlab.jejakroda.data.local.entity.MediaAttachmentEntity
import com.ezlab.jejakroda.data.local.entity.NotificationSettingEntity
import com.ezlab.jejakroda.data.local.entity.OdometerLogEntity
import com.ezlab.jejakroda.data.local.entity.ServiceRecordEntity
import com.ezlab.jejakroda.data.local.entity.ServiceRecordItemEntity
import com.ezlab.jejakroda.data.local.entity.VehicleChecklistEntity
import com.ezlab.jejakroda.data.local.entity.VehicleDocumentEntity
import com.ezlab.jejakroda.data.local.entity.VehicleEntity

@Dao
interface BackupDao {
    // === READ ALL ===
    @Query("SELECT * FROM expense_categories")
    suspend fun getAllExpenseCategories(): List<ExpenseCategoryEntity>

    @Query("SELECT * FROM maintenance_components")
    suspend fun getAllMaintenanceComponents(): List<MaintenanceComponentEntity>

    @Query("SELECT * FROM vehicles")
    suspend fun getAllVehicles(): List<VehicleEntity>

    @Query("SELECT * FROM odometer_logs")
    suspend fun getAllOdometerLogs(): List<OdometerLogEntity>

    @Query("SELECT * FROM service_records")
    suspend fun getAllServiceRecords(): List<ServiceRecordEntity>

    @Query("SELECT * FROM service_record_items")
    suspend fun getAllServiceRecordItems(): List<ServiceRecordItemEntity>

    @Query("SELECT * FROM maintenance_schedules")
    suspend fun getAllMaintenanceSchedules(): List<MaintenanceScheduleEntity>

    @Query("SELECT * FROM maintenance_logs")
    suspend fun getAllMaintenanceLogs(): List<MaintenanceLogEntity>

    @Query("SELECT * FROM expenses")
    suspend fun getAllExpenses(): List<ExpenseEntity>

    @Query("SELECT * FROM vehicle_documents")
    suspend fun getAllVehicleDocuments(): List<VehicleDocumentEntity>

    @Query("SELECT * FROM vehicle_checklists")
    suspend fun getAllVehicleChecklists(): List<VehicleChecklistEntity>

    @Query("SELECT * FROM checklist_items")
    suspend fun getAllChecklistItems(): List<ChecklistItemEntity>

    @Query("SELECT * FROM fuel_logs")
    suspend fun getAllFuelLogs(): List<FuelLogEntity>

    @Query("SELECT * FROM notification_settings")
    suspend fun getAllNotificationSettings(): List<NotificationSettingEntity>

    @Query("SELECT * FROM media_attachments")
    suspend fun getAllMediaAttachments(): List<MediaAttachmentEntity>

    // === CLEAR ALL (URUTAN CHILD -> PARENT AMAN FK) ===
    @Query("DELETE FROM notification_dispatch_logs")
    suspend fun clearNotificationDispatchLogs()

    @Query("DELETE FROM media_attachments")
    suspend fun clearMediaAttachments()

    @Query("DELETE FROM notification_settings")
    suspend fun clearNotificationSettings()

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    @Query("DELETE FROM checklist_items")
    suspend fun clearChecklistItems()

    @Query("DELETE FROM vehicle_checklists")
    suspend fun clearVehicleChecklists()

    @Query("DELETE FROM fuel_logs")
    suspend fun clearFuelLogs()

    @Query("DELETE FROM vehicle_documents")
    suspend fun clearVehicleDocuments()

    @Query("DELETE FROM maintenance_logs")
    suspend fun clearMaintenanceLogs()

    @Query("DELETE FROM service_record_items")
    suspend fun clearServiceRecordItems()

    @Query("DELETE FROM maintenance_schedules")
    suspend fun clearMaintenanceSchedules()

    @Query("DELETE FROM service_records")
    suspend fun clearServiceRecords()

    @Query("DELETE FROM odometer_logs")
    suspend fun clearOdometerLogs()

    @Query("DELETE FROM vehicles")
    suspend fun clearVehicles()

    @Query("DELETE FROM maintenance_components")
    suspend fun clearMaintenanceComponents()

    @Query("DELETE FROM expense_categories")
    suspend fun clearExpenseCategories()

    // === UPSERT BULK (URUTAN PARENT -> CHILD AMAN FK) ===
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenseCategories(items: List<ExpenseCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaintenanceComponents(items: List<MaintenanceComponentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicles(items: List<VehicleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOdometerLogs(items: List<OdometerLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServiceRecords(items: List<ServiceRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServiceRecordItems(items: List<ServiceRecordItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaintenanceSchedules(items: List<MaintenanceScheduleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaintenanceLogs(items: List<MaintenanceLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenses(items: List<ExpenseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicleDocuments(items: List<VehicleDocumentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicleChecklists(items: List<VehicleChecklistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChecklistItems(items: List<ChecklistItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFuelLogs(items: List<FuelLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotificationSettings(items: List<NotificationSettingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaAttachments(items: List<MediaAttachmentEntity>)
}
