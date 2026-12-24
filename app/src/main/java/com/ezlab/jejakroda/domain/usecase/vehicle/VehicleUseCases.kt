package com.ezlab.jejakroda.domain.usecase.vehicle

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleFormInput
import com.ezlab.jejakroda.domain.repository.MaintenanceRepository
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ObserveVehiclesUseCase(
    private val vehicleRepository: VehicleRepository
) {
    operator fun invoke(includeArchived: Boolean = false): Flow<List<Vehicle>> =
        vehicleRepository.observeVehicles(includeArchived)
}

class ObserveVehicleDetailUseCase(
    private val vehicleRepository: VehicleRepository
) {
    operator fun invoke(vehicleId: String): Flow<Vehicle?> =
        vehicleRepository.observeVehicleById(vehicleId)
}

class AddVehicleUseCase(
    private val vehicleRepository: VehicleRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val mediaStorageRepository: MediaStorageRepository,
    private val validator: VehicleValidator,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(
        rawInput: VehicleFormInput,
        photoSourceUri: String? = null,
        applyDefaultTemplates: Boolean = true
    ): AppResult<Vehicle> {
        val currentYear = dateTimeProvider.today().year
        val validation = validator.validate(rawInput, currentYear, validateInitialOdometer = true)
        if (!validation.isValid) {
            val firstError = validation.nameError
                ?: validation.brandError
                ?: validation.modelError
                ?: validation.yearError
                ?: validation.odometerError
                ?: "Data kendaraan tidak valid"
            return AppResult.Error(AppError.Validation(field = "vehicle", message = firstError))
        }

        val sanitized = validator.sanitizeInput(rawInput)
        val now = dateTimeProvider.nowMillis()
        val vehicleId = UUID.randomUUID().toString()
        val initialKm = sanitized.initialOdometerKm ?: 0.0
        val shouldBePrimary = sanitized.isPrimary || vehicleRepository.countActiveVehicles() == 0

        var savedPhoto: MediaAttachment? = null
        if (!photoSourceUri.isNullOrBlank()) {
            when (
                val mediaResult = mediaStorageRepository.saveCompressedImage(
                    sourceUriString = photoSourceUri,
                    vehicleId = vehicleId,
                    ownerType = MediaOwnerType.VEHICLE_PHOTO,
                    ownerId = vehicleId
                )
            ) {
                is AppResult.Success -> savedPhoto = mediaResult.data
                is AppResult.Error -> return mediaResult
            }
        }

        val vehicle = Vehicle(
            id = vehicleId,
            name = sanitized.name,
            vehicleType = sanitized.vehicleType,
            brand = sanitized.brand,
            model = sanitized.model,
            manufactureYear = sanitized.manufactureYear ?: currentYear,
            licensePlate = sanitized.licensePlate,
            vinNumber = sanitized.vinNumber,
            engineNumber = sanitized.engineNumber,
            photoAttachmentId = savedPhoto?.id,
            photoAbsolutePath = savedPhoto?.let { mediaStorageRepository.resolveAbsolutePath(it.relativePath) },
            purchaseDate = sanitized.purchaseDate,
            initialOdometerKm = initialKm,
            currentOdometerKm = initialKm,
            currentCumulativeKm = initialKm,
            isPrimary = shouldBePrimary,
            isArchived = false,
            notes = sanitized.notes,
            createdAt = now,
            updatedAt = now
        )

        val result = vehicleRepository.addVehicle(vehicle, savedPhoto)
        if (result is AppResult.Error && savedPhoto != null) {
            mediaStorageRepository.deletePhysicalFile(savedPhoto.relativePath)
        } else if (result is AppResult.Success && applyDefaultTemplates) {
            maintenanceRepository.applyTemplatesForVehicle(result.data)
        }
        return result
    }
}

class UpdateVehicleUseCase(
    private val vehicleRepository: VehicleRepository,
    private val mediaStorageRepository: MediaStorageRepository,
    private val validator: VehicleValidator,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(
        vehicleId: String,
        rawInput: VehicleFormInput,
        newPhotoSourceUri: String? = null,
        removeExistingPhoto: Boolean = false
    ): AppResult<Vehicle> {
        val existing = vehicleRepository.getVehicleById(vehicleId)
            ?: return AppResult.Error(AppError.NotFound("Vehicle", vehicleId))

        val currentYear = dateTimeProvider.today().year
        val validation = validator.validate(rawInput, currentYear, validateInitialOdometer = false)
        if (!validation.isValid) {
            val firstError = validation.nameError
                ?: validation.brandError
                ?: validation.modelError
                ?: validation.yearError
                ?: "Data kendaraan tidak valid"
            return AppResult.Error(AppError.Validation(field = "vehicle", message = firstError))
        }

        val sanitized = validator.sanitizeInput(rawInput.copy(vehicleType = existing.vehicleType))
        val now = dateTimeProvider.nowMillis()

        var newPhoto: MediaAttachment? = null
        if (!newPhotoSourceUri.isNullOrBlank()) {
            when (
                val mediaResult = mediaStorageRepository.saveCompressedImage(
                    sourceUriString = newPhotoSourceUri,
                    vehicleId = vehicleId,
                    ownerType = MediaOwnerType.VEHICLE_PHOTO,
                    ownerId = vehicleId
                )
            ) {
                is AppResult.Success -> newPhoto = mediaResult.data
                is AppResult.Error -> return mediaResult
            }
        }

        val updatedPhotoId = when {
            newPhoto != null -> newPhoto.id
            removeExistingPhoto -> null
            else -> existing.photoAttachmentId
        }
        val updatedPhotoPath = when {
            newPhoto != null -> mediaStorageRepository.resolveAbsolutePath(newPhoto.relativePath)
            removeExistingPhoto -> null
            else -> existing.photoAbsolutePath
        }

        val updatedVehicle = existing.copy(
            name = sanitized.name,
            brand = sanitized.brand,
            model = sanitized.model,
            manufactureYear = sanitized.manufactureYear ?: existing.manufactureYear,
            licensePlate = sanitized.licensePlate,
            vinNumber = sanitized.vinNumber,
            engineNumber = sanitized.engineNumber,
            photoAttachmentId = updatedPhotoId,
            photoAbsolutePath = updatedPhotoPath,
            purchaseDate = sanitized.purchaseDate,
            isPrimary = sanitized.isPrimary,
            notes = sanitized.notes,
            updatedAt = now
        )

        val result = vehicleRepository.updateVehicle(
            vehicle = updatedVehicle,
            newPhotoAttachment = newPhoto,
            removeExistingPhoto = removeExistingPhoto || newPhoto != null
        )
        if (result is AppResult.Error && newPhoto != null) {
            mediaStorageRepository.deletePhysicalFile(newPhoto.relativePath)
        }
        return result
    }
}

class SetPrimaryVehicleUseCase(
    private val vehicleRepository: VehicleRepository
) {
    suspend operator fun invoke(vehicleId: String): AppResult<Unit> =
        vehicleRepository.setPrimaryVehicle(vehicleId)
}

class ArchiveVehicleUseCase(
    private val vehicleRepository: VehicleRepository
) {
    suspend operator fun invoke(vehicleId: String, archived: Boolean): AppResult<Unit> =
        vehicleRepository.setArchived(vehicleId, archived)
}

class DeleteVehicleUseCase(
    private val vehicleRepository: VehicleRepository
) {
    suspend operator fun invoke(vehicleId: String): AppResult<Unit> =
        vehicleRepository.deleteVehicle(vehicleId)
}
