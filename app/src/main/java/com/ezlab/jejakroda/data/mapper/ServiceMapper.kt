package com.ezlab.jejakroda.data.mapper

import com.ezlab.jejakroda.data.local.dao.ServiceRecordWithItems
import com.ezlab.jejakroda.data.local.entity.ServiceRecordEntity
import com.ezlab.jejakroda.data.local.entity.ServiceRecordItemEntity
import com.ezlab.jejakroda.domain.model.ServicePhotoItem
import com.ezlab.jejakroda.domain.model.ServiceRecord
import com.ezlab.jejakroda.domain.model.ServiceRecordItem

fun ServiceRecordWithItems.toDomain(photos: List<ServicePhotoItem> = emptyList()): ServiceRecord =
    ServiceRecord(
        id = record.id,
        vehicleId = record.vehicleId,
        serviceDate = record.serviceDate,
        odometerKm = record.odometerKm,
        cumulativeDistanceKm = record.cumulativeDistanceKm,
        serviceType = record.serviceType,
        workshopName = record.workshopName,
        partsCost = record.partsCost,
        laborCost = record.laborCost,
        totalCost = record.totalCost,
        notes = record.notes,
        items = items.map { it.toDomain() },
        photos = photos,
        createdAt = record.createdAt,
        updatedAt = record.updatedAt
    )

fun ServiceRecordItemEntity.toDomain(): ServiceRecordItem = ServiceRecordItem(
    id = id,
    serviceRecordId = serviceRecordId,
    itemType = itemType,
    componentId = componentId,
    scheduleId = scheduleId,
    itemNameSnapshot = itemNameSnapshot,
    quantity = quantity,
    unitCost = unitCost,
    subtotalCost = subtotalCost,
    didResetSchedule = didResetSchedule,
    notes = notes
)

fun ServiceRecord.toEntity(): ServiceRecordEntity = ServiceRecordEntity(
    id = id,
    vehicleId = vehicleId,
    serviceDate = serviceDate,
    odometerKm = odometerKm,
    cumulativeDistanceKm = cumulativeDistanceKm,
    serviceType = serviceType,
    workshopName = workshopName,
    partsCost = partsCost,
    laborCost = laborCost,
    totalCost = totalCost,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ServiceRecordItem.toEntity(): ServiceRecordItemEntity = ServiceRecordItemEntity(
    id = id,
    serviceRecordId = serviceRecordId,
    itemType = itemType,
    componentId = componentId,
    scheduleId = scheduleId,
    itemNameSnapshot = itemNameSnapshot,
    quantity = quantity,
    unitCost = unitCost,
    subtotalCost = subtotalCost,
    didResetSchedule = didResetSchedule,
    notes = notes
)
