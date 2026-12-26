package com.ezlab.jejakroda.data.mapper

import com.ezlab.jejakroda.data.local.entity.ChecklistItemEntity
import com.ezlab.jejakroda.data.local.entity.FuelLogEntity
import com.ezlab.jejakroda.data.local.entity.VehicleChecklistEntity
import com.ezlab.jejakroda.domain.model.ChecklistItem
import com.ezlab.jejakroda.domain.model.FuelLog
import com.ezlab.jejakroda.domain.model.VehicleChecklist

fun ChecklistItemEntity.toDomain(): ChecklistItem = ChecklistItem(
    id = id,
    checklistId = checklistId,
    itemName = itemName,
    conditionStatus = conditionStatus,
    sortOrder = sortOrder,
    notes = notes
)

fun ChecklistItem.toEntity(): ChecklistItemEntity = ChecklistItemEntity(
    id = id,
    checklistId = checklistId,
    itemName = itemName,
    conditionStatus = conditionStatus,
    sortOrder = sortOrder,
    notes = notes
)

fun VehicleChecklistEntity.toDomain(items: List<ChecklistItem> = emptyList()): VehicleChecklist =
    VehicleChecklist(
        id = id,
        vehicleId = vehicleId,
        checklistType = checklistType,
        title = title,
        checkedDate = checkedDate,
        odometerKm = odometerKm,
        goodCount = goodCount,
        needsCheckCount = needsCheckCount,
        needsRepairCount = needsRepairCount,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt,
        items = items
    )

fun VehicleChecklist.toEntity(): VehicleChecklistEntity = VehicleChecklistEntity(
    id = id,
    vehicleId = vehicleId,
    checklistType = checklistType,
    title = title,
    checkedDate = checkedDate,
    odometerKm = odometerKm,
    goodCount = goodCount,
    needsCheckCount = needsCheckCount,
    needsRepairCount = needsRepairCount,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun FuelLogEntity.toDomain(): FuelLog = FuelLog(
    id = id,
    vehicleId = vehicleId,
    refuelDate = refuelDate,
    recordedAt = recordedAt,
    odometerKm = odometerKm,
    cumulativeDistanceKm = cumulativeDistanceKm,
    volumeLiters = volumeLiters,
    pricePerLiter = pricePerLiter,
    totalCost = totalCost,
    fuelType = fuelType,
    isFullTank = isFullTank,
    isMissedPrevious = isMissedPrevious,
    calculatedKmPerLiter = calculatedKmPerLiter,
    calculatedCostPerKm = calculatedCostPerKm,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun FuelLog.toEntity(): FuelLogEntity = FuelLogEntity(
    id = id,
    vehicleId = vehicleId,
    refuelDate = refuelDate,
    recordedAt = recordedAt,
    odometerKm = odometerKm,
    cumulativeDistanceKm = cumulativeDistanceKm,
    volumeLiters = volumeLiters,
    pricePerLiter = pricePerLiter,
    totalCost = totalCost,
    fuelType = fuelType,
    isFullTank = isFullTank,
    isMissedPrevious = isMissedPrevious,
    calculatedKmPerLiter = calculatedKmPerLiter,
    calculatedCostPerKm = calculatedCostPerKm,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)
