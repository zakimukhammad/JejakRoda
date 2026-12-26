package com.ezlab.jejakroda.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ezlab.jejakroda.data.local.dao.BackupDao
import com.ezlab.jejakroda.data.local.dao.ChecklistDao
import com.ezlab.jejakroda.data.local.dao.DocumentDao
import com.ezlab.jejakroda.data.local.dao.ExpenseCategoryDao
import com.ezlab.jejakroda.data.local.dao.ExpenseDao
import com.ezlab.jejakroda.data.local.dao.FuelLogDao
import com.ezlab.jejakroda.data.local.dao.MaintenanceComponentDao
import com.ezlab.jejakroda.data.local.dao.MaintenanceLogDao
import com.ezlab.jejakroda.data.local.dao.MaintenanceScheduleDao
import com.ezlab.jejakroda.data.local.dao.MediaAttachmentDao
import com.ezlab.jejakroda.data.local.dao.NotificationDispatchLogDao
import com.ezlab.jejakroda.data.local.dao.NotificationSettingDao
import com.ezlab.jejakroda.data.local.dao.OdometerDao
import com.ezlab.jejakroda.data.local.dao.ServiceDao
import com.ezlab.jejakroda.data.local.dao.VehicleDao
import com.ezlab.jejakroda.data.local.entity.ChecklistItemEntity
import com.ezlab.jejakroda.data.local.entity.ExpenseCategoryEntity
import com.ezlab.jejakroda.data.local.entity.ExpenseEntity
import com.ezlab.jejakroda.data.local.entity.FuelLogEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceComponentEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceLogEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceScheduleEntity
import com.ezlab.jejakroda.data.local.entity.MediaAttachmentEntity
import com.ezlab.jejakroda.data.local.entity.NotificationDispatchLogEntity
import com.ezlab.jejakroda.data.local.entity.NotificationSettingEntity
import com.ezlab.jejakroda.data.local.entity.OdometerLogEntity
import com.ezlab.jejakroda.data.local.entity.ServiceRecordEntity
import com.ezlab.jejakroda.data.local.entity.ServiceRecordItemEntity
import com.ezlab.jejakroda.data.local.entity.VehicleChecklistEntity
import com.ezlab.jejakroda.data.local.entity.VehicleDocumentEntity
import com.ezlab.jejakroda.data.local.entity.VehicleEntity
import com.ezlab.jejakroda.domain.maintenance.MaintenanceTemplates
import com.ezlab.jejakroda.domain.model.NotificationSetting

@Database(
    entities = [
        ExpenseCategoryEntity::class,
        VehicleEntity::class,
        OdometerLogEntity::class,
        MediaAttachmentEntity::class,
        ServiceRecordEntity::class,
        ServiceRecordItemEntity::class,
        ExpenseEntity::class,
        MaintenanceComponentEntity::class,
        MaintenanceScheduleEntity::class,
        MaintenanceLogEntity::class,
        NotificationSettingEntity::class,
        NotificationDispatchLogEntity::class,
        VehicleDocumentEntity::class,
        VehicleChecklistEntity::class,
        ChecklistItemEntity::class,
        FuelLogEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class JejakRodaDatabase : RoomDatabase() {

    abstract fun expenseCategoryDao(): ExpenseCategoryDao
    abstract fun vehicleDao(): VehicleDao
    abstract fun odometerDao(): OdometerDao
    abstract fun mediaAttachmentDao(): MediaAttachmentDao
    abstract fun serviceDao(): ServiceDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun maintenanceComponentDao(): MaintenanceComponentDao
    abstract fun maintenanceScheduleDao(): MaintenanceScheduleDao
    abstract fun maintenanceLogDao(): MaintenanceLogDao
    abstract fun notificationSettingDao(): NotificationSettingDao
    abstract fun notificationDispatchLogDao(): NotificationDispatchLogDao
    abstract fun documentDao(): DocumentDao
    abstract fun checklistDao(): ChecklistDao
    abstract fun fuelLogDao(): FuelLogDao
    abstract fun backupDao(): BackupDao

    companion object {
        const val DATABASE_NAME = "jejak_roda.db"

        fun create(context: Context): JejakRodaDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                JejakRodaDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(
                    DatabaseMigrations.MIGRATION_1_2,
                    DatabaseMigrations.MIGRATION_2_3
                )
                .addCallback(DatabaseCallback())
                // DILARANG menggunakan fallbackToDestructiveMigration() untuk melindungi data pengguna
                .build()
        }
    }

    private class DatabaseCallback : Callback() {
        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            db.execSQL("PRAGMA foreign_keys = ON;")
        }

        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            prepopulateExpenseCategories(db)
            prepopulateMaintenanceComponents(db)
            prepopulateDefaultNotificationSettings(db)
        }

        private fun prepopulateExpenseCategories(db: SupportSQLiteDatabase) {
            val defaults = listOf(
                arrayOf("cat-routine-service-0001", "ROUTINE_SERVICE", "Servis Rutin", "build", "#0F172A", 1, 0, 1),
                arrayOf("cat-spare-parts-0002", "SPARE_PARTS", "Suku Cadang", "settings", "#84CC16", 1, 0, 2),
                arrayOf("cat-repair-0003", "REPAIR", "Perbaikan", "handyman", "#EA580C", 1, 0, 3),
                arrayOf("cat-fuel-0004", "FUEL", "Bahan Bakar", "local_gas_station", "#2563EB", 1, 0, 4),
                arrayOf("cat-tax-0005", "TAX", "Pajak", "receipt_long", "#7C3AED", 1, 0, 5),
                arrayOf("cat-insurance-0006", "INSURANCE", "Asuransi", "verified_user", "#0D9488", 1, 0, 6),
                arrayOf("cat-administration-0007", "ADMINISTRATION", "Biaya Administrasi", "description", "#D97706", 1, 0, 7),
                arrayOf("cat-other-0008", "OTHER", "Lainnya", "more_horiz", "#64748B", 1, 0, 8)
            )
            defaults.forEach { row ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO expense_categories
                    (id, code, name, icon_name, color_hex, is_system_default, is_archived, sort_order)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    row
                )
            }
        }

        private fun prepopulateMaintenanceComponents(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            MaintenanceTemplates.allSystemTemplates.forEach { tpl ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO maintenance_components
                    (id, name, category, applicable_vehicle_type, default_tracking_mode,
                     default_interval_km, default_interval_months, default_interval_days,
                     description, is_system_template, is_active, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    arrayOf<Any?>(
                        tpl.id,
                        tpl.name,
                        tpl.category.name,
                        tpl.applicableVehicleType?.name,
                        tpl.defaultTrackingMode.name,
                        tpl.defaultIntervalKm,
                        tpl.defaultIntervalMonths,
                        tpl.defaultIntervalDays,
                        tpl.description,
                        1,
                        1,
                        now,
                        now
                    )
                )
            }
        }

        private fun prepopulateDefaultNotificationSettings(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                INSERT OR IGNORE INTO notification_settings
                (id, vehicle_id, enable_approaching, enable_due_overdue, enable_document_expiry,
                 enable_odometer_reminder, odometer_reminder_interval_days,
                 enable_inspection_reminder, inspection_reminder_interval_days,
                 preferred_hour, preferred_minute, overdue_repeat_days, updated_at)
                VALUES (?, NULL, 1, 1, 1, 1, 14, 1, 30, 8, 0, 7, ?)
                """.trimIndent(),
                arrayOf<Any>(NotificationSetting.GLOBAL_DEFAULT_ID, System.currentTimeMillis())
            )
        }
    }
}
