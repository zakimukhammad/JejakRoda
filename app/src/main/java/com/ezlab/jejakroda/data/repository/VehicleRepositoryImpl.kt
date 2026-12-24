package com.ezlab.jejakroda.data.repository

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.data.local.dao.MediaAttachmentDao
import com.ezlab.jejakroda.data.local.dao.OdometerDao
import com.ezlab.jejakroda.data.local.dao.VehicleDao
import com.ezlab.jejakroda.data.local.database.TransactionRunner
import com.ezlab.jejakroda.data.local.entity.OdometerLogEntity
import com.ezlab.jejakroda.data.mapper.toDomain
import com.ezlab.jejakroda.data.mapper.toEntity
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class VehicleRepositoryImpl(
    private val vehicleDao: VehicleDao,
    private val odometerDao: OdometerDao,
    private val mediaAttachmentDao: MediaAttachmentDao,
    private val mediaStorageRepository: MediaStorageRepository,
    private val transactionRunner: TransactionRunner,
    private val dateTimeProvider: DateTimeProvider,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) : VehicleRepository {

    override fun observeVehicles(includeArchived: Boolean): Flow<List<Vehicle>> {
        return vehicleDao.observeVehicles(includeArchived).map { entities ->
            entities.map { entity ->
                val photoPath = entity.photoAttachmentId?.let { id ->
                    mediaAttachmentDao.getById(id)?.relativePath?.let(mediaStorageRepository::resolveAbsolutePath)
                }
                entity.toDomain(photoAbsolutePath = photoPath)
            }
        }
    }

    override fun observeVehicleById(vehicleId: String): Flow<Vehicle?> {
        return vehicleDao.observeVehicleById(vehicleId).map { entity ->
            entity?.let {
                val photoPath = it.photoAttachmentId?.let { id ->
                    mediaAttachmentDao.getById(id)?.relativePath?.let(mediaStorageRepository::resolveAbsolutePath)
                }
                it.toDomain(photoAbsolutePath = photoPath)
            }
        }
    }

    override suspend fun getVehicleById(vehicleId: String): Vehicle? = withContext(dispatchers.io) {
        val entity = vehicleDao.getById(vehicleId) ?: return@withContext null
        val photoPath = entity.photoAttachmentId?.let { id ->
            mediaAttachmentDao.getById(id)?.relativePath?.let(mediaStorageRepository::resolveAbsolutePath)
        }
        entity.toDomain(photoAbsolutePath = photoPath)
    }

    override suspend fun countActiveVehicles(): Int = withContext(dispatchers.io) {
        vehicleDao.countActiveVehicles()
    }

    override suspend fun addVehicle(
        vehicle: Vehicle,
        photoAttachment: MediaAttachment?
    ): AppResult<Vehicle> = withContext(dispatchers.io) {
        try {
            transactionRunner.runInTransaction {
                if (vehicle.isPrimary) {
                    vehicleDao.clearAllPrimary()
                }
                vehicleDao.insert(vehicle.toEntity())

                if (photoAttachment != null) {
                    mediaAttachmentDao.insert(photoAttachment.toEntity())
                }

                // Buat entri odometer awal secara atomik sesuai DATABASE_DESIGN.md
                val initialLog = OdometerLogEntity(
                    id = UUID.randomUUID().toString(),
                    vehicleId = vehicle.id,
                    odometerKm = vehicle.initialOdometerKm,
                    cumulativeDistanceKm = vehicle.initialOdometerKm,
                    deltaKm = 0.0,
                    entryType = OdometerEntryType.INITIAL,
                    recordedDate = dateTimeProvider.today(),
                    recordedAt = vehicle.createdAt,
                    notes = "Kilometer awal pendaftaran kendaraan",
                    createdAt = vehicle.createdAt,
                    updatedAt = vehicle.createdAt
                )
                odometerDao.insert(initialLog)
            }
            AppResult.Success(vehicle)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal menambah kendaraan", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    override suspend fun updateVehicle(
        vehicle: Vehicle,
        newPhotoAttachment: MediaAttachment?,
        removeExistingPhoto: Boolean
    ): AppResult<Vehicle> = withContext(dispatchers.io) {
        try {
            val oldAttachmentsToDelete = mutableListOf<String>()
            transactionRunner.runInTransaction {
                if (removeExistingPhoto) {
                    val existingPhotos = mediaAttachmentDao.getByOwner(
                        MediaOwnerType.VEHICLE_PHOTO,
                        vehicle.id
                    )
                    oldAttachmentsToDelete += existingPhotos.map { it.relativePath }
                    mediaAttachmentDao.deleteByOwner(MediaOwnerType.VEHICLE_PHOTO, vehicle.id)
                }

                if (vehicle.isPrimary) {
                    vehicleDao.clearAllPrimary()
                }
                vehicleDao.update(vehicle.toEntity())

                if (newPhotoAttachment != null) {
                    mediaAttachmentDao.insert(newPhotoAttachment.toEntity())
                }
            }

            // Post-commit cleanup file fisik foto lama
            oldAttachmentsToDelete.forEach { mediaStorageRepository.deletePhysicalFile(it) }
            AppResult.Success(vehicle)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal memperbarui kendaraan ${vehicle.id}", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    override suspend fun setPrimaryVehicle(vehicleId: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                transactionRunner.runInTransaction {
                    vehicleDao.clearAllPrimary()
                    vehicleDao.markPrimary(vehicleId, dateTimeProvider.nowMillis())
                }
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menandai kendaraan utama $vehicleId", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun setArchived(vehicleId: String, archived: Boolean): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                vehicleDao.setArchived(vehicleId, archived, dateTimeProvider.nowMillis())
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal mengubah status arsip $vehicleId", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun deleteVehicle(vehicleId: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                val pathsToDelete = mutableListOf<String>()
                transactionRunner.runInTransaction {
                    pathsToDelete += mediaAttachmentDao.getAllByVehicle(vehicleId).map { it.relativePath }
                    vehicleDao.deleteById(vehicleId)
                }
                // Post-commit cleanup seluruh file fisik milik kendaraan
                pathsToDelete.forEach { mediaStorageRepository.deletePhysicalFile(it) }
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menghapus kendaraan $vehicleId", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    companion object {
        private const val TAG = "VehicleRepositoryImpl"
    }
}
