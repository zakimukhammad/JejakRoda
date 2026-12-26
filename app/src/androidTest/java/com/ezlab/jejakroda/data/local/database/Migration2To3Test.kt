package com.ezlab.jejakroda.data.local.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration2To3Test {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        JejakRodaDatabase::class.java
    )

    @Test
    fun migrate1Through3PreservesAllUserDataAndSupportsChecklistsAndFuelLogs() {
        val dbName = "migration_1_2_3_test_db"
        val now = 1_798_089_600_000L

        helper.createDatabase(dbName, 1).apply {
            execSQL("PRAGMA foreign_keys = ON;")
            execSQL(
                """
                INSERT INTO expense_categories
                (id, code, name, icon_name, color_hex, is_system_default, is_archived, sort_order)
                VALUES ('cat-fuel', 'FUEL', 'Bahan Bakar', 'local_gas_station', '#2563EB', 1, 0, 4)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO vehicles
                (id, name, vehicle_type, brand, model, manufacture_year, initial_odometer_km,
                 current_odometer_km, current_cumulative_km, is_primary, is_archived, created_at, updated_at)
                VALUES ('v1', 'Vario 160', 'MOTORCYCLE', 'Honda', 'Vario 160', 2024, 1000.0, 5000.0, 5000.0, 1, 0, $now, $now)
                """.trimIndent()
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            dbName,
            3,
            true,
            DatabaseMigrations.MIGRATION_1_2,
            DatabaseMigrations.MIGRATION_2_3
        )

        migratedDb.execSQL("PRAGMA foreign_keys = ON;")

        // Uji tabel baru vehicle_checklists + checklist_items
        migratedDb.execSQL(
            """
            INSERT INTO vehicle_checklists
            (id, vehicle_id, checklist_type, title, checked_date, odometer_km, good_count,
             needs_check_count, needs_repair_count, notes, created_at, updated_at)
            VALUES ('chk-1', 'v1', 'ROUTINE', 'Cek Rutin', '2026-12-26', 5000.0, 6, 1, 0, NULL, $now, $now)
            """.trimIndent()
        )
        migratedDb.execSQL(
            """
            INSERT INTO checklist_items
            (id, checklist_id, item_name, condition_status, sort_order, notes)
            VALUES ('ci-1', 'chk-1', 'Ban', 'GOOD', 0, NULL)
            """.trimIndent()
        )

        // Uji tabel baru fuel_logs + relasi 1:1 expenses.fuel_log_id
        migratedDb.execSQL(
            """
            INSERT INTO fuel_logs
            (id, vehicle_id, refuel_date, recorded_at, odometer_km, cumulative_distance_km,
             volume_liters, price_per_liter, total_cost, fuel_type, is_full_tank, is_missed_previous,
             calculated_km_per_liter, calculated_cost_per_km, notes, created_at, updated_at)
            VALUES ('fuel-1', 'v1', '2026-12-26', $now, 5000.0, 5000.0,
                    4.5, 13000.0, 58500.0, 'Pertamax', 1, 0, NULL, NULL, NULL, $now, $now)
            """.trimIndent()
        )
        migratedDb.execSQL(
            """
            INSERT INTO expenses
            (id, vehicle_id, category_id, source_type, service_record_id, document_id, fuel_log_id,
             title, amount, expense_date, notes, created_at, updated_at)
            VALUES ('exp-f1', 'v1', 'cat-fuel', 'FUEL_LOG', NULL, NULL, 'fuel-1',
                    'Isi BBM Pertamax', 58500.0, '2026-12-26', NULL, $now, $now)
            """.trimIndent()
        )

        migratedDb.query("SELECT COUNT(*) FROM fuel_logs WHERE vehicle_id = 'v1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1, c.getInt(0))
        }
        migratedDb.query("SELECT COUNT(*) FROM checklist_items WHERE checklist_id = 'chk-1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1, c.getInt(0))
        }
        migratedDb.close()
    }
}
