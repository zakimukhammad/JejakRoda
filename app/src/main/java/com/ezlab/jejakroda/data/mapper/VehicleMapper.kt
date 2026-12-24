package com.ezlab.jejakroda.data.mapper

import com.ezlab.jejakroda.data.local.entity.MediaAttachmentEntity
import com.ezlab.jejakroda.data.local.entity.VehicleEntity
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.Vehicle

fun VehicleEntity.toDomain(photoAbsolutePath: String? = null): Vehicle = Vehicle(
    id = id,
    name = name,
    vehicleType = vehicleType,
    brand = brand,
    model = model,
    manufactureYear = manufactureYear,
    licensePlate = licensePlate,
    vinNumber = vinNumber,
    engineNumber = engineNumber,
    photoAttachmentId = photoAttachmentId,
    photoAbsolutePath = photoAbsolutePath,
    purchaseDate = purchaseDate,
    initialOdometerKm = initialOdometerKm,
    currentOdometerKm = currentOdometerKm,
    currentCumulativeKm = currentCumulativeKm,
    isPrimary = isPrimary,
    isArchived = isArchived,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Vehicle.toEntity(): VehicleEntity = VehicleEntity(
    id = id,
    name = name,
    vehicleType = vehicleType,
    brand = brand,
    model = model,
    manufactureYear = manufactureYear,
    licensePlate = licensePlate,
    vinNumber = vinNumber,
    engineNumber = engineNumber,
    photoAttachmentId = photoAttachmentId,
    purchaseDate = purchaseDate,
    initialOdometerKm = initialOdometerKm,
    currentOdometerKm = currentOdometerKm,
    currentCumulativeKm = currentCumulativeKm,
    isPrimary = isPrimary,
    isArchived = isArchived,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MediaAttachmentEntity.toDomain(): MediaAttachment = MediaAttachment(
    id = id,
    vehicleId = vehicleId,
    ownerType = ownerType,
    ownerId = ownerId,
    relativePath = relativePath,
    mimeType = mimeType,
    fileSizeBytes = fileSizeBytes,
    sha256Hash = sha256Hash,
    createdAt = createdAt
)

fun MediaAttachment.toEntity(): MediaAttachmentEntity = MediaAttachmentEntity(
    id = id,
    vehicleId = vehicleId,
    ownerType = ownerType,
    ownerId = ownerId,
    relativePath = relativePath,
    mimeType = mimeType,
    fileSizeBytes = fileSizeBytes,
    sha256Hash = sha256Hash,
    createdAt = createdAt
)
