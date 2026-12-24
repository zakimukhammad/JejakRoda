package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.Vehicle
import kotlinx.coroutines.flow.Flow

interface VehicleRepository {
    fun observeVehicles(includeArchived: Boolean = false): Flow<List<Vehicle>>
    fun observeVehicleById(vehicleId: String): Flow<Vehicle?>
    suspend fun getVehicleById(vehicleId: String): Vehicle?
    suspend fun countActiveVehicles(): Int
    suspend fun addVehicle(
        vehicle: Vehicle,
        photoAttachment: MediaAttachment?
    ): AppResult<Vehicle>
    suspend fun updateVehicle(
        vehicle: Vehicle,
        newPhotoAttachment: MediaAttachment?,
        removeExistingPhoto: Boolean
    ): AppResult<Vehicle>
    suspend fun setPrimaryVehicle(vehicleId: String): AppResult<Unit>
    suspend fun setArchived(vehicleId: String, archived: Boolean): AppResult<Unit>
    suspend fun deleteVehicle(vehicleId: String): AppResult<Unit>
}

interface MediaStorageRepository {
    suspend fun saveCompressedImage(
        sourceUriString: String,
        vehicleId: String,
        ownerType: MediaOwnerType,
        ownerId: String
    ): AppResult<MediaAttachment>

    suspend fun deletePhysicalFile(relativePath: String)
    fun resolveAbsolutePath(relativePath: String): String
}
