package com.ezlab.jejakroda.domain.usecase.fuel

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.maintenance.FuelEfficiencyCalculator
import com.ezlab.jejakroda.domain.model.FuelLog
import com.ezlab.jejakroda.domain.model.FuelSummary
import com.ezlab.jejakroda.domain.model.VehicleType
import com.ezlab.jejakroda.domain.repository.FuelLogRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

data class FuelLogsDashboardData(
    val logsDesc: List<FuelLog>,
    val summary: FuelSummary
)

class ObserveFuelLogsUseCase(
    private val fuelLogRepository: FuelLogRepository,
    private val calculator: FuelEfficiencyCalculator
) {
    operator fun invoke(vehicleId: String): Flow<FuelLogsDashboardData> {
        return fuelLogRepository.observeFuelLogsDesc(vehicleId).map { logsDesc ->
            val calc = calculator.recalculateChain(logsDesc.asReversed())
            FuelLogsDashboardData(
                logsDesc = calc.updatedLogsAsc.asReversed(),
                summary = calc.summary
            )
        }
    }
}

class SaveFuelLogUseCase(
    private val vehicleRepository: VehicleRepository,
    private val fuelLogRepository: FuelLogRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(
        existingId: String?,
        vehicleId: String,
        refuelDate: LocalDate,
        odometerKm: Double,
        volumeLiters: Double,
        pricePerLiter: Double,
        totalCost: Double,
        fuelType: String,
        isFullTank: Boolean,
        isMissedPrevious: Boolean,
        syncOdometer: Boolean,
        recordExpense: Boolean,
        notes: String?
    ): AppResult<FuelLog> {
        val vehicle = vehicleRepository.getVehicleById(vehicleId)
            ?: return AppResult.Error(AppError.NotFound("Kendaraan", vehicleId))

        if (vehicle.vehicleType == VehicleType.BICYCLE) {
            return AppResult.Error(
                AppError.Validation("vehicleType", "Catatan konsumsi BBM tidak berlaku untuk kendaraan jenis Sepeda.")
            )
        }
        if (odometerKm < 0.0 || !odometerKm.isFinite()) {
            return AppResult.Error(AppError.Validation("odometerKm", "Kilometer tidak valid."))
        }
        if (volumeLiters <= 0.0 || !volumeLiters.isFinite()) {
            return AppResult.Error(AppError.Validation("volumeLiters", "Volume BBM harus lebih dari 0 liter."))
        }
        if (pricePerLiter < 0.0 || totalCost < 0.0) {
            return AppResult.Error(AppError.Validation("totalCost", "Harga dan total biaya tidak boleh negatif."))
        }
        val cleanFuelType = fuelType.trim().ifEmpty { "BBM" }

        val existing = existingId?.let { fuelLogRepository.getFuelLogById(it) }
        val now = dateTimeProvider.nowMillis()
        val recordedAt = if (existing != null && existing.refuelDate == refuelDate) {
            existing.recordedAt
        } else {
            val today = dateTimeProvider.today()
            if (refuelDate == today) now else refuelDate.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        }

        // Estimasi cumulativeDistanceKm selaras dengan offset panel kendaraan saat ini
        val panelOffset = (vehicle.currentCumulativeKm - vehicle.currentOdometerKm).coerceAtLeast(0.0)
        val cumulativeKm = existing?.takeIf { it.odometerKm == odometerKm }?.cumulativeDistanceKm
            ?: (odometerKm + panelOffset)

        val resolvedPricePerLiter = if (pricePerLiter > 0.0) pricePerLiter else (totalCost / volumeLiters)
        val resolvedTotalCost = if (totalCost > 0.0) totalCost else (volumeLiters * pricePerLiter)

        val log = FuelLog(
            id = existing?.id ?: UUID.randomUUID().toString(),
            vehicleId = vehicleId,
            refuelDate = refuelDate,
            recordedAt = recordedAt,
            odometerKm = odometerKm,
            cumulativeDistanceKm = cumulativeKm,
            volumeLiters = volumeLiters,
            pricePerLiter = resolvedPricePerLiter,
            totalCost = resolvedTotalCost,
            fuelType = cleanFuelType,
            isFullTank = isFullTank,
            isMissedPrevious = isMissedPrevious,
            calculatedKmPerLiter = null,
            calculatedCostPerKm = null,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        return fuelLogRepository.saveFuelLog(
            log = log,
            syncOdometer = syncOdometer,
            recordExpense = recordExpense
        )
    }
}

class DeleteFuelLogUseCase(
    private val fuelLogRepository: FuelLogRepository
) {
    suspend operator fun invoke(fuelLogId: String): AppResult<Unit> =
        fuelLogRepository.deleteFuelLog(fuelLogId)
}
