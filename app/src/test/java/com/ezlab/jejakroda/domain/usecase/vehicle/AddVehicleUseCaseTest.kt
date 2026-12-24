package com.ezlab.jejakroda.domain.usecase.vehicle

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleFormInput
import com.ezlab.jejakroda.domain.model.VehicleType
import com.ezlab.jejakroda.domain.repository.MaintenanceRepository
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class AddVehicleUseCaseTest {

    private lateinit var vehicleRepository: VehicleRepository
    private lateinit var maintenanceRepository: MaintenanceRepository
    private lateinit var mediaStorageRepository: MediaStorageRepository
    private lateinit var dateTimeProvider: DateTimeProvider
    private lateinit var useCase: AddVehicleUseCase

    @Before
    fun setUp() {
        vehicleRepository = mockk()
        maintenanceRepository = mockk(relaxed = true)
        mediaStorageRepository = mockk(relaxed = true)
        dateTimeProvider = mockk {
            every { today() } returns LocalDate.of(2026, 12, 24)
            every { nowMillis() } returns 1_798_089_600_000L
        }
        useCase = AddVehicleUseCase(
            vehicleRepository = vehicleRepository,
            maintenanceRepository = maintenanceRepository,
            mediaStorageRepository = mediaStorageRepository,
            validator = VehicleValidator(),
            dateTimeProvider = dateTimeProvider
        )
    }

    @Test
    fun firstVehicleIsAutomaticallyMarkedPrimary() = runTest {
        coEvery { vehicleRepository.countActiveVehicles() } returns 0
        val capturedVehicle = slot<Vehicle>()
        coEvery { vehicleRepository.addVehicle(capture(capturedVehicle), null) } answers {
            AppResult.Success(capturedVehicle.captured)
        }

        val result = useCase(
            rawInput = VehicleFormInput(
                name = "Vario 160",
                vehicleType = VehicleType.MOTORCYCLE,
                brand = "Honda",
                model = "Vario 160 ABS",
                manufactureYear = 2024,
                licensePlate = "B 4321 ABC",
                vinNumber = null,
                engineNumber = null,
                purchaseDate = null,
                initialOdometerKm = 1200.0,
                isPrimary = false,
                notes = null
            )
        )

        assertTrue(result is AppResult.Success)
        assertTrue(capturedVehicle.captured.isPrimary)
        assertEquals(1200.0, capturedVehicle.captured.currentOdometerKm, 0.001)
        assertEquals(1200.0, capturedVehicle.captured.currentCumulativeKm, 0.001)
        coVerify(exactly = 1) { vehicleRepository.addVehicle(any(), null) }
    }

    @Test
    fun invalidInputReturnsValidationErrorWithoutCallingRepository() = runTest {
        val result = useCase(
            rawInput = VehicleFormInput(
                name = "",
                vehicleType = VehicleType.CAR,
                brand = "Toyota",
                model = "Innova",
                manufactureYear = 2023,
                licensePlate = null,
                vinNumber = null,
                engineNumber = null,
                purchaseDate = null,
                initialOdometerKm = -5.0,
                isPrimary = false,
                notes = null
            )
        )

        assertTrue(result is AppResult.Error && result.error is AppError.Validation)
        coVerify(exactly = 0) { vehicleRepository.addVehicle(any(), any()) }
    }
}
