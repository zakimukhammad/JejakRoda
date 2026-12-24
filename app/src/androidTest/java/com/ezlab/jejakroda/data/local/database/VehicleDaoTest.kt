package com.ezlab.jejakroda.data.local.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ezlab.jejakroda.data.local.entity.OdometerLogEntity
import com.ezlab.jejakroda.data.local.entity.VehicleEntity
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.VehicleType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class VehicleDaoTest {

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
    fun singlePrimaryVehicleAndCascadeDeleteIsolation() = runTest {
        val vehicleDao = database.vehicleDao()
        val odometerDao = database.odometerDao()
        val now = 1_798_089_600_000L

        val car = VehicleEntity(
            id = "veh-car-1",
            name = "Avanza",
            vehicleType = VehicleType.CAR,
            brand = "Toyota",
            model = "Avanza",
            manufactureYear = 2022,
            licensePlate = "B 1234 XY",
            vinNumber = null,
            engineNumber = null,
            photoAttachmentId = null,
            purchaseDate = null,
            initialOdometerKm = 10000.0,
            currentOdometerKm = 10000.0,
            currentCumulativeKm = 10000.0,
            isPrimary = true,
            isArchived = false,
            notes = null,
            createdAt = now,
            updatedAt = now
        )
        val bike = car.copy(
            id = "veh-bike-1",
            name = "Polygon",
            vehicleType = VehicleType.BICYCLE,
            brand = "Polygon",
            model = "Strattos",
            licensePlate = null,
            initialOdometerKm = 50.5,
            currentOdometerKm = 50.5,
            currentCumulativeKm = 50.5,
            isPrimary = false
        )

        vehicleDao.insert(car)
        vehicleDao.insert(bike)

        odometerDao.insert(
            OdometerLogEntity(
                id = "odo-car-1",
                vehicleId = car.id,
                odometerKm = 10000.0,
                cumulativeDistanceKm = 10000.0,
                entryType = OdometerEntryType.INITIAL,
                recordedDate = LocalDate.of(2026, 12, 24),
                recordedAt = now,
                createdAt = now,
                updatedAt = now
            )
        )
        odometerDao.insert(
            OdometerLogEntity(
                id = "odo-bike-1",
                vehicleId = bike.id,
                odometerKm = 50.5,
                cumulativeDistanceKm = 50.5,
                entryType = OdometerEntryType.INITIAL,
                recordedDate = LocalDate.of(2026, 12, 24),
                recordedAt = now,
                createdAt = now,
                updatedAt = now
            )
        )

        // Ganti primary ke bike -> car harus otomatis isPrimary = false
        vehicleDao.clearAllPrimary()
        vehicleDao.markPrimary(bike.id, now + 1000)

        val updatedCar = vehicleDao.getById(car.id)!!
        val updatedBike = vehicleDao.getById(bike.id)!!
        assertFalse(updatedCar.isPrimary)
        assertTrue(updatedBike.isPrimary)

        // Hapus car -> odometer car terhapus (CASCADE), data bike tetap utuh
        vehicleDao.deleteById(car.id)
        assertEquals(0, odometerDao.observeByVehicle(car.id).first().size)
        assertEquals(1, odometerDao.observeByVehicle(bike.id).first().size)
    }
}
