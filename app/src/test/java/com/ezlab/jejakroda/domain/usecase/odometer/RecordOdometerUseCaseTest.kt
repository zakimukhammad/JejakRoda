package com.ezlab.jejakroda.domain.usecase.odometer

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.OdometerInputMode
import com.ezlab.jejakroda.domain.model.OdometerLog
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleType
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import com.ezlab.jejakroda.domain.repository.OdometerRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class RecordOdometerUseCaseTest {

    private lateinit var vehicleRepository: VehicleRepository
    private lateinit var odometerRepository: OdometerRepository
    private lateinit var mediaStorageRepository: MediaStorageRepository
    private lateinit var dateTimeProvider: DateTimeProvider
    private lateinit var useCase: RecordOdometerUseCase

    @Before
    fun setUp() {
        vehicleRepository = mockk()
        odometerRepository = mockk()
        mediaStorageRepository = mockk(relaxed = true)
        dateTimeProvider = mockk {
            every { today() } returns LocalDate.of(2026, 12, 24)
            every { nowMillis() } returns 1_798_089_600_000L
        }
        useCase = RecordOdometerUseCase(
            vehicleRepository = vehicleRepository,
            odometerRepository = odometerRepository,
            mediaStorageRepository = mediaStorageRepository,
            dateTimeProvider = dateTimeProvider
        )
    }

    @Test
    fun rejectsLowerOdometerWithStructuredLowerFieldCode() = runTest {
        coEvery { vehicleRepository.getVehicleById("v1") } returns sampleVehicle("v1", VehicleType.CAR, 20000.0)
        coEvery { odometerRepository.getLatestLog("v1") } returns OdometerLog(
            id = "log1",
            vehicleId = "v1",
            odometerKm = 20000.0,
            cumulativeDistanceKm = 20000.0,
            deltaKm = 0.0,
            entryType = OdometerEntryType.INITIAL,
            recordedDate = LocalDate.of(2026, 12, 1),
            recordedAt = 1000L,
            createdAt = 1000L,
            updatedAt = 1000L
        )

        val result = useCase(vehicleId = "v1", inputValueKm = 19500.0)
        assertTrue(result is AppResult.Error)
        val error = (result as AppResult.Error).error as AppError.Validation
        assertEquals(RecordOdometerUseCase.FIELD_ODOMETER_LOWER, error.field)
    }

    @Test
    fun bicycleAddDistanceModeAddsDecimalDistanceToCurrentOdometer() = runTest {
        coEvery { vehicleRepository.getVehicleById("bike1") } returns sampleVehicle("bike1", VehicleType.BICYCLE, 100.0)
        coEvery { odometerRepository.getLatestLog("bike1") } returns null
        val captured = slot<OdometerLog>()
        coEvery { odometerRepository.recordOdometer(capture(captured), null) } answers {
            AppResult.Success(captured.captured)
        }

        val result = useCase(
            vehicleId = "bike1",
            inputValueKm = 15.5,
            inputMode = OdometerInputMode.ADD_DISTANCE
        )

        assertTrue(result is AppResult.Success)
        assertEquals(115.5, captured.captured.odometerKm, 0.001)
        assertEquals(15.5, captured.captured.deltaKm, 0.001)
    }

    private fun sampleVehicle(id: String, type: VehicleType, km: Double) = Vehicle(
        id = id,
        name = "Test",
        vehicleType = type,
        brand = "Brand",
        model = "Model",
        manufactureYear = 2024,
        initialOdometerKm = km,
        currentOdometerKm = km,
        currentCumulativeKm = km,
        createdAt = 1000L,
        updatedAt = 1000L
    )
}
