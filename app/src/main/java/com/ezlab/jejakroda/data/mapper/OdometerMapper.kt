package com.ezlab.jejakroda.data.mapper

import com.ezlab.jejakroda.data.local.entity.OdometerLogEntity
import com.ezlab.jejakroda.domain.model.OdometerLog

fun OdometerLogEntity.toDomain(photoAbsolutePath: String? = null): OdometerLog = OdometerLog(
    id = id,
    vehicleId = vehicleId,
    odometerKm = odometerKm,
    cumulativeDistanceKm = cumulativeDistanceKm,
    deltaKm = deltaKm,
    entryType = entryType,
    previousPanelKm = previousPanelKm,
    recordedDate = recordedDate,
    recordedAt = recordedAt,
    notes = notes,
    photoAttachmentId = photoAttachmentId,
    photoAbsolutePath = photoAbsolutePath,
    sourceReferenceId = sourceReferenceId,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun OdometerLog.toEntity(): OdometerLogEntity = OdometerLogEntity(
    id = id,
    vehicleId = vehicleId,
    odometerKm = odometerKm,
    cumulativeDistanceKm = cumulativeDistanceKm,
    deltaKm = deltaKm,
    entryType = entryType,
    previousPanelKm = previousPanelKm,
    recordedDate = recordedDate,
    recordedAt = recordedAt,
    notes = notes,
    photoAttachmentId = photoAttachmentId,
    sourceReferenceId = sourceReferenceId,
    createdAt = createdAt,
    updatedAt = updatedAt
)
