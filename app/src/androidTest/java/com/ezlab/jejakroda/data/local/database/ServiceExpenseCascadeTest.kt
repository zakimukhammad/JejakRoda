package com.ezlab.jejakroda.data.local.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ezlab.jejakroda.data.local.entity.ExpenseCategoryEntity
import com.ezlab.jejakroda.data.local.entity.ExpenseEntity
import com.ezlab.jejakroda.data.local.entity.ServiceRecordEntity
import com.ezlab.jejakroda.data.local.entity.VehicleEntity
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import com.ezlab.jejakroda.domain.model.ServiceType
import com.ezlab.jejakroda.domain.model.VehicleType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ServiceExpenseCascadeTest {

    private lateinit var database: JejakRodaDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, JejakRodaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        database.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = ON;")
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun deletingServiceRecordCascadesLinkedExpenseWithoutOrphans() = runTest {
        val now = 1_798_089_600_000L
        database.expenseCategoryDao().insert(
            ExpenseCategoryEntity(
                id = "cat-routine",
                code = "ROUTINE_SERVICE",
                name = "Servis Rutin",
                iconName = "build",
                colorHex = "#0F172A",
                isSystemDefault = true
            )
        )
        database.vehicleDao().insert(
            VehicleEntity(
                id = "v1",
                name = "Avanza",
                vehicleType = VehicleType.CAR,
                brand = "Toyota",
                model = "Avanza",
                manufactureYear = 2022,
                licensePlate = null,
                vinNumber = null,
                engineNumber = null,
                photoAttachmentId = null,
                purchaseDate = null,
                initialOdometerKm = 10000.0,
                currentOdometerKm = 10000.0,
                currentCumulativeKm = 10000.0,
                notes = null,
                createdAt = now,
                updatedAt = now
            )
        )
        database.serviceDao().upsertRecord(
            ServiceRecordEntity(
                id = "srv-1",
                vehicleId = "v1",
                serviceDate = LocalDate.of(2026, 12, 24),
                odometerKm = 15000.0,
                cumulativeDistanceKm = 15000.0,
                serviceType = ServiceType.OIL_CHANGE,
                workshopName = "Bengkel Resmi",
                partsCost = 350000.0,
                laborCost = 150000.0,
                totalCost = 500000.0,
                notes = null,
                createdAt = now,
                updatedAt = now
            )
        )
        database.expenseDao().upsert(
            ExpenseEntity(
                id = "exp-1",
                vehicleId = "v1",
                categoryId = "cat-routine",
                sourceType = ExpenseSourceType.SERVICE_RECORD,
                serviceRecordId = "srv-1",
                title = "Servis • Bengkel Resmi",
                amount = 500000.0,
                expenseDate = LocalDate.of(2026, 12, 24),
                notes = null,
                createdAt = now,
                updatedAt = now
            )
        )

        assertEquals(500000.0, database.expenseDao().getByServiceRecordId("srv-1")!!.amount, 0.001)

        // Hapus servis -> expense tertaut ikut terhapus (ON DELETE CASCADE)
        database.serviceDao().deleteRecordById("srv-1")
        assertNull(database.expenseDao().getByServiceRecordId("srv-1"))
    }
}
