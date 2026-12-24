package com.ezlab.jejakroda.domain.usecase.odometer

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.maintenance.OdometerMetricsCalculator
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.OdometerInputMode
import com.ezlab.jejakroda.domain.model.OdometerLog
import com.ezlab.jejakroda.domain.model.OdometerMetrics
import com.ezlab.jejakroda.domain.model.VehicleType
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import com.ezlab.jejakroda.domain.repository.OdometerRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

data class OdometerHistorySnapshot(
    val logsDesc: List<OdometerLog>,
    val metrics: OdometerMetrics
)

class ObserveOdometerHistoryUseCase(
    private val odometerRepository: OdometerRepository,
    private val calculator: OdometerMetricsCalculator,
    private val dateTimeProvider: DateTimeProvider
) {
    operator fun invoke(
        vehicleId: String,
        latestServiceCumulativeKm: Double? = null
    ): Flow<OdometerHistorySnapshot> {
        return odometerRepository.observeOdometerLogs(vehicleId).map { logsDesc ->
            val logsAsc = logsDesc.asReversed()
            val metrics = calculator.calculateMetrics(
                logsAsc = logsAsc,
                latestServiceCumulativeKm = latestServiceCumulativeKm,
                today = dateTimeProvider.today()
            )
            OdometerHistorySnapshot(logsDesc = logsDesc, metrics = metrics)
        }
    }
}

class RecordOdometerUseCase(
    private val vehicleRepository: VehicleRepository,
    private val odometerRepository: OdometerRepository,
    private val mediaStorageRepository: MediaStorageRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(
        vehicleId: String,
        inputValueKm: Double,
        inputMode: OdometerInputMode = OdometerInputMode.TOTAL_KM,
        recordedDate: LocalDate = dateTimeProvider.today(),
        notes: String? = null,
        photoSourceUri: String? = null
    ): AppResult<OdometerLog> {
        val vehicle = vehicleRepository.getVehicleById(vehicleId)
            ?: return AppResult.Error(AppError.NotFound("Vehicle", vehicleId))

        if (inputValueKm < 0.0) {
            return AppResult.Error(
                AppError.Validation(FIELD_ODOMETER, "Kilometer tidak boleh bernilai negatif.")
            )
        }

        val effectiveKm = if (vehicle.vehicleType == VehicleType.BICYCLE && inputMode == OdometerInputMode.ADD_DISTANCE) {
            if (inputValueKm == 0.0) {
                return AppResult.Error(
                    AppError.Validation(FIELD_ODOMETER, "Jarak tambahan harus lebih dari 0 km.")
                )
            }
            vehicle.currentOdometerKm + inputValueKm
        } else {
            inputValueKm
        }

        val latest = odometerRepository.getLatestLog(vehicleId)
        val baselinePanelKm = latest?.odometerKm ?: vehicle.currentOdometerKm
        if (effectiveKm < baselinePanelKm) {
            return AppResult.Error(
                AppError.Validation(
                    field = FIELD_ODOMETER_LOWER,
                    message = "Kilometer baru ($effectiveKm km) lebih rendah dari catatan terakhir ($baselinePanelKm km)."
                )
            )
        }

        val now = dateTimeProvider.nowMillis()
        val logId = UUID.randomUUID().toString()
        var savedPhoto: MediaAttachment? = null
        if (!photoSourceUri.isNullOrBlank()) {
            when (
                val mediaResult = mediaStorageRepository.saveCompressedImage(
                    sourceUriString = photoSourceUri,
                    vehicleId = vehicleId,
                    ownerType = MediaOwnerType.ODOMETER_PHOTO,
                    ownerId = logId
                )
            ) {
                is AppResult.Success -> savedPhoto = mediaResult.data
                is AppResult.Error -> return mediaResult
            }
        }

        val deltaKm = effectiveKm - baselinePanelKm
        val baseCumulative = latest?.cumulativeDistanceKm ?: vehicle.currentCumulativeKm
        val newLog = OdometerLog(
            id = logId,
            vehicleId = vehicleId,
            odometerKm = effectiveKm,
            cumulativeDistanceKm = baseCumulative + deltaKm,
            deltaKm = deltaKm,
            entryType = OdometerEntryType.REGULAR,
            recordedDate = recordedDate,
            recordedAt = now,
            notes = notes?.trim()?.ifBlank { null },
            photoAttachmentId = savedPhoto?.id,
            photoAbsolutePath = savedPhoto?.let { mediaStorageRepository.resolveAbsolutePath(it.relativePath) },
            createdAt = now,
            updatedAt = now
        )

        val result = odometerRepository.recordOdometer(newLog, savedPhoto)
        if (result is AppResult.Error && savedPhoto != null) {
            mediaStorageRepository.deletePhysicalFile(savedPhoto.relativePath)
        }
        return result
    }

    companion object {
        const val FIELD_ODOMETER = "odometer"
        const val FIELD_ODOMETER_LOWER = "odometer_lower_than_previous"
    }
}

class CorrectOdometerUseCase(
    private val odometerRepository: OdometerRepository,
    private val calculator: OdometerMetricsCalculator
) {
    suspend operator fun invoke(
        vehicleId: String,
        logId: String,
        newOdometerKm: Double,
        reason: String
    ): AppResult<Unit> {
        val trimmedReason = reason.trim()
        if (trimmedReason.isEmpty()) {
            return AppResult.Error(
                AppError.Validation("reason", "Alasan koreksi wajib diisi.")
            )
        }
        val logsAsc = odometerRepository.getOdometerLogsAsc(vehicleId)
        val boundError = calculator.validateCorrectionBounds(logsAsc, logId, newOdometerKm)
        if (boundError != null) {
            return AppResult.Error(AppError.Validation("odometer", boundError))
        }
        return odometerRepository.correctOdometerLog(vehicleId, logId, newOdometerKm, trimmedReason)
    }
}

class ResetOdometerUseCase(
    private val odometerRepository: OdometerRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(
        vehicleId: String,
        previousPanelKm: Double?,
        newPanelStartKm: Double,
        recordedDate: LocalDate = dateTimeProvider.today(),
        notes: String? = null
    ): AppResult<OdometerLog> {
        if (newPanelStartKm < 0.0) {
            return AppResult.Error(
                AppError.Validation("newPanelStartKm", "Angka awal panel baru tidak boleh negatif.")
            )
        }
        val latest = odometerRepository.getLatestLog(vehicleId)
        if (previousPanelKm != null && latest != null && previousPanelKm < latest.odometerKm) {
            return AppResult.Error(
                AppError.Validation(
                    "previousPanelKm",
                    "Angka akhir panel lama tidak boleh kurang dari catatan terakhir (${latest.odometerKm.toLong()} km)."
                )
            )
        }
        return odometerRepository.resetOdometer(
            vehicleId = vehicleId,
            previousPanelKm = previousPanelKm,
            newPanelStartKm = newPanelStartKm,
            recordedDate = recordedDate,
            recordedAt = dateTimeProvider.nowMillis(),
            notes = notes?.trim()?.ifBlank { "Reset / penggantian panel odometer" }
        )
    }
}

class DeleteOdometerLogUseCase(
    private val odometerRepository: OdometerRepository
) {
    suspend operator fun invoke(vehicleId: String, logId: String): AppResult<Unit> {
        val logs = odometerRepository.getOdometerLogsAsc(vehicleId)
        if (logs.size <= 1) {
            return AppResult.Error(
                AppError.Validation("odometer", "Catatan odometer awal satu-satunya tidak dapat dihapus.")
            )
        }
        return odometerRepository.deleteOdometerLog(vehicleId, logId)
    }
}
