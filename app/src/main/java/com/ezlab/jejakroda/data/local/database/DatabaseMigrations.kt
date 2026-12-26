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
}
