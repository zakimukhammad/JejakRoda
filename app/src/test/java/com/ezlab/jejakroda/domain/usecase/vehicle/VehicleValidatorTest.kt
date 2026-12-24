package com.ezlab.jejakroda.domain.usecase.vehicle

import com.ezlab.jejakroda.domain.model.VehicleFormInput
import com.ezlab.jejakroda.domain.model.VehicleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleValidatorTest {

    private val validator = VehicleValidator()

    @Test
    fun validCarInputPassesValidation() {
        val input = VehicleFormInput(
            name = "Avanza Keluarga",
            vehicleType = VehicleType.CAR,
            brand = "Toyota",
            model = "Avanza G",
            manufactureYear = 2022,
            licensePlate = "B 1234 XYZ",
            vinNumber = "MHF123",
            engineNumber = "1NR123",
            purchaseDate = null,
            initialOdometerKm = 15000.0,
            isPrimary = true,
            notes = "Mobil harian"
        )
        val result = validator.validate(input, currentYear = 2026)
        assertTrue(result.isValid)
    }

    @Test
    fun rejectsEmptyRequiredFieldsInvalidYearAndNegativeOdometer() {
        val input = VehicleFormInput(
            name = "   ",
            vehicleType = VehicleType.MOTORCYCLE,
            brand = "",
            model = "",
            manufactureYear = 1880,
            licensePlate = null,
            vinNumber = null,
            engineNumber = null,
            purchaseDate = null,
            initialOdometerKm = -10.0,
            isPrimary = false,
            notes = null
        )
        val result = validator.validate(input, currentYear = 2026)
        assertFalse(result.isValid)
        assertNotNull(result.nameError)
        assertNotNull(result.brandError)
        assertNotNull(result.modelError)
        assertNotNull(result.yearError)
        assertNotNull(result.odometerError)
    }

    @Test
    fun sanitizeClearsEngineNumberAndLicensePlateForBicycle() {
        val input = VehicleFormInput(
            name = "  Polygon Strattos  ",
            vehicleType = VehicleType.BICYCLE,
            brand = " Polygon ",
            model = " Strattos S4 ",
            manufactureYear = 2025,
            licensePlate = "B 9999 XX",
            vinNumber = "FRM-001",
            engineNumber = "ENG-SHOULD-BE-CLEARED",
            purchaseDate = null,
            initialOdometerKm = 12.5,
            isPrimary = false,
            notes = "  Sepeda akhir pekan  "
        )
        val sanitized = validator.sanitizeInput(input)
        assertEquals("Polygon Strattos", sanitized.name)
        assertNull(sanitized.licensePlate)
        assertNull(sanitized.engineNumber)
        assertEquals("FRM-001", sanitized.vinNumber)
        assertEquals("Sepeda akhir pekan", sanitized.notes)
    }
}
