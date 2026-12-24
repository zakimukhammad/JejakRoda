package com.ezlab.jejakroda.domain.usecase.vehicle

import com.ezlab.jejakroda.domain.model.VehicleFormInput
import com.ezlab.jejakroda.domain.model.VehicleType

data class VehicleValidationResult(
    val nameError: String? = null,
    val brandError: String? = null,
    val modelError: String? = null,
    val yearError: String? = null,
    val odometerError: String? = null
) {
    val isValid: Boolean
        get() = nameError == null &&
            brandError == null &&
            modelError == null &&
            yearError == null &&
            odometerError == null
}

class VehicleValidator {
    fun validate(
        input: VehicleFormInput,
        currentYear: Int,
        validateInitialOdometer: Boolean = true
    ): VehicleValidationResult {
        val maxYear = currentYear + 1
        return VehicleValidationResult(
            nameError = if (input.name.trim().isEmpty()) {
                "Nama kendaraan wajib diisi"
            } else null,
            brandError = if (input.brand.trim().isEmpty()) {
                "Merek kendaraan wajib diisi"
            } else null,
            modelError = if (input.model.trim().isEmpty()) {
                "Model atau tipe kendaraan wajib diisi"
            } else null,
            yearError = when {
                input.manufactureYear == null -> "Tahun produksi wajib diisi"
                input.manufactureYear < MIN_MANUFACTURE_YEAR || input.manufactureYear > maxYear ->
                    "Tahun produksi harus antara $MIN_MANUFACTURE_YEAR dan $maxYear"
                else -> null
            },
            odometerError = if (validateInitialOdometer) {
                when {
                    input.initialOdometerKm == null -> "Kilometer awal wajib diisi"
                    input.initialOdometerKm < 0.0 -> "Kilometer awal tidak boleh negatif"
                    else -> null
                }
            } else null
        )
    }

    fun sanitizeInput(input: VehicleFormInput): VehicleFormInput {
        val isBicycle = input.vehicleType == VehicleType.BICYCLE
        return input.copy(
            name = input.name.trim(),
            brand = input.brand.trim(),
            model = input.model.trim(),
            licensePlate = if (isBicycle) null else input.licensePlate?.trim()?.ifBlank { null },
            vinNumber = input.vinNumber?.trim()?.ifBlank { null },
            engineNumber = if (isBicycle) null else input.engineNumber?.trim()?.ifBlank { null },
            notes = input.notes?.trim()?.ifBlank { null }
        )
    }

    companion object {
        const val MIN_MANUFACTURE_YEAR = 1900
    }
}
