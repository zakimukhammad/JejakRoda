package com.ezlab.jejakroda.data.local.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration1To2Test {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        JejakRodaDatabase::class.java.canonicalName!!,
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate1To2PreservesExistingDataAndAddsVehicleDocuments() {
        val dbName = "migration_1_2_test_db"
        val now = 1_798_089_600_000L

        helper.createDatabase(dbName, 1).apply {
            execSQL("PRAGMA foreign_keys = ON;")
            execSQL(
                """
                INSERT INTO expense_categories
                (id, code, name, icon_name, color_hex, is_system_default, is_archived, sort_order)
                VALUES ('cat-tax', 'TAX', 'Pajak', 'receipt_long', '#7C3AED', 1, 0, 5)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO vehicles
                (id, name, vehicle_type, brand, model, manufacture_year, initial_odometer_km,
                 current_odometer_km, current_cumulative_km, is_primary, is_archived, created_at, updated_at)
                VALUES ('v1', 'Avanza Keluarga', 'CAR', 'Toyota', 'Avanza', 2022, 10000.0, 25000.0, 25000.0, 1, 0, $now, $now)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO expenses
                (id, vehicle_id, category_id, source_type, service_record_id, title, amount, expense_date, notes, created_at, updated_at)
                VALUES ('exp-v1', 'v1', 'cat-tax', 'MANUAL', NULL, 'Bayar Pajak Lama', 2500000.0, '2026-01-10', NULL, $now, $now)
                """.trimIndent()
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            dbName,
            2,
            true,
            DatabaseMigrations.MIGRATION_1_2
        )

        // 1. Verifikasi data kendaraan dan pengeluaran v1 tetap utuh 100%
        migratedDb.query("SELECT name, current_odometer_km FROM vehicles WHERE id = 'v1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Avanza Keluarga", cursor.getString(0))
            assertEquals(25000.0, cursor.getDouble(1), 0.001)
        }
        migratedDb.query("SELECT title, amount, document_id FROM expenses WHERE id = 'exp-v1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Bayar Pajak Lama", cursor.getString(0))
            assertEquals(2500000.0, cursor.getDouble(1), 0.001)
            assertTrue(cursor.isNull(2))
        }

        // 2. Verifikasi tabel baru vehicle_documents & relasi expenses.document_id dapat dipakai
        migratedDb.execSQL("PRAGMA foreign_keys = ON;")
        migratedDb.execSQL(
            """
            INSERT INTO vehicle_documents
            (id, vehicle_id, document_type, title, document_number, issue_date, expiry_date,
             reminder_days_before, is_reminder_enabled, estimated_cost, notes, created_at, updated_at)
            VALUES ('doc-1', 'v1', 'VEHICLE_TAX', 'Pajak Tahunan', 'STNK-01', '2026-01-10', '2027-01-10',
                    30, 1, 2500000.0, NULL, $now, $now)
            """.trimIndent()
        )
        migratedDb.execSQL(
            """
            INSERT INTO expenses
            (id, vehicle_id, category_id, source_type, service_record_id, document_id, title, amount, expense_date, notes, created_at, updated_at)
            VALUES ('exp-doc', 'v1', 'cat-tax', 'DOCUMENT_RENEWAL', NULL, 'doc-1', 'Perpanjangan Pajak', 2500000.0, '2026-12-26', NULL, $now, $now)
            """.trimIndent()
        )
        migratedDb.query("SELECT COUNT(*) FROM vehicle_documents WHERE vehicle_id = 'v1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        migratedDb.close()
    }
}
