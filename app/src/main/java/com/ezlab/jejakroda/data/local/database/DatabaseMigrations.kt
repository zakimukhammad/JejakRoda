package com.ezlab.jejakroda.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {

    /**
     * Migrasi Room v1 (MVP V1.0) -> v2 (Phase 7 V1.1):
     * - Menambahkan tabel `vehicle_documents` untuk STNK, Pajak, Asuransi, dan dokumen lainnya.
     * - Menambahkan kolom nullable `document_id` pada tabel `expenses` dengan FK ON DELETE SET NULL
     *   agar pencatatan biaya perpanjangan dokumen terhubung rapi tanpa menghapus histori pengeluaran
     *   apabila dokumen dihapus.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `vehicle_documents` (
                    `id` TEXT NOT NULL,
                    `vehicle_id` TEXT NOT NULL,
                    `document_type` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `document_number` TEXT,
                    `issue_date` TEXT,
                    `expiry_date` TEXT NOT NULL,
                    `reminder_days_before` INTEGER NOT NULL,
                    `is_reminder_enabled` INTEGER NOT NULL,
                    `estimated_cost` REAL,
                    `notes` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`vehicle_id`) REFERENCES `vehicles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS `idx_documents_vehicle_expiry`
                ON `vehicle_documents` (`vehicle_id`, `expiry_date`)
                """.trimIndent()
            )
            db.execSQL(
                """
                ALTER TABLE `expenses`
                ADD COLUMN `document_id` TEXT DEFAULT NULL
                REFERENCES `vehicle_documents`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS `idx_expenses_document_id`
                ON `expenses` (`document_id`)
                """.trimIndent()
            )
        }
    }

    /**
     * Migrasi Room v2 (Phase 7) -> v3 (Phase 8 V1.1):
     * - Menambahkan tabel `vehicle_checklists`, `checklist_items`, dan `fuel_logs`.
     * - Menambahkan kolom nullable `fuel_log_id` pada tabel `expenses` dengan FK ON DELETE CASCADE
     *   serta UNIQUE INDEX `idx_expenses_fuel_unique` agar 1 catatan BBM hanya memiliki maks 1 baris pengeluaran.
     */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `vehicle_checklists` (
                    `id` TEXT NOT NULL,
                    `vehicle_id` TEXT NOT NULL,
                    `checklist_type` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `checked_date` TEXT NOT NULL,
                    `odometer_km` REAL,
                    `good_count` INTEGER NOT NULL,
                    `needs_check_count` INTEGER NOT NULL,
                    `needs_repair_count` INTEGER NOT NULL,
                    `notes` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`vehicle_id`) REFERENCES `vehicles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS `idx_checklists_vehicle_date`
                ON `vehicle_checklists` (`vehicle_id`, `checked_date`)
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `checklist_items` (
                    `id` TEXT NOT NULL,
                    `checklist_id` TEXT NOT NULL,
                    `item_name` TEXT NOT NULL,
                    `condition_status` TEXT NOT NULL,
                    `sort_order` INTEGER NOT NULL,
                    `notes` TEXT,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`checklist_id`) REFERENCES `vehicle_checklists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS `idx_checklist_items_parent`
                ON `checklist_items` (`checklist_id`, `sort_order`)
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `fuel_logs` (
                    `id` TEXT NOT NULL,
                    `vehicle_id` TEXT NOT NULL,
                    `refuel_date` TEXT NOT NULL,
                    `recorded_at` INTEGER NOT NULL,
                    `odometer_km` REAL NOT NULL,
                    `cumulative_distance_km` REAL NOT NULL,
                    `volume_liters` REAL NOT NULL,
                    `price_per_liter` REAL NOT NULL,
                    `total_cost` REAL NOT NULL,
                    `fuel_type` TEXT NOT NULL,
                    `is_full_tank` INTEGER NOT NULL,
                    `is_missed_previous` INTEGER NOT NULL,
                    `calculated_km_per_liter` REAL,
                    `calculated_cost_per_km` REAL,
                    `notes` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`vehicle_id`) REFERENCES `vehicles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS `idx_fuel_vehicle_time`
                ON `fuel_logs` (`vehicle_id`, `recorded_at`)
                """.trimIndent()
            )

            db.execSQL(
                """
                ALTER TABLE `expenses`
                ADD COLUMN `fuel_log_id` TEXT DEFAULT NULL
                REFERENCES `fuel_logs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE UNIQUE INDEX IF NOT EXISTS `idx_expenses_fuel_unique`
                ON `expenses` (`fuel_log_id`)
                """.trimIndent()
            )
        }
    }
}
