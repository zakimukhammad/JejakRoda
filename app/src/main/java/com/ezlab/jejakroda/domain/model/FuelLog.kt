package com.ezlab.jejakroda.domain.model

import java.time.LocalDate

data class FuelLog(
    val id: String,
    val vehicleId: String,
    val refuelDate: LocalDate,
    val recordedAt: Long,
    val odometerKm: Double,
    val cumulativeDistanceKm: Double,
    val volumeLiters: Double,
    val pricePerLiter: Double,
    val totalCost: Double,
    val fuelType: String,
    val isFullTank: Boolean = true,
    val isMissedPrevious: Boolean = false,
    val calculatedKmPerLiter: Double? = null,
    val calculatedCostPerKm: Double? = null,
    val notes: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class FuelSummary(
    val totalLiters: Double = 0.0,
    val totalCost: Double = 0.0,
    val totalValidDistanceKm: Double = 0.0,
    val averageKmPerLiter: Double? = null,
    val averageCostPerKm: Double? = null,
    val latestKmPerLiter: Double? = null,
    val totalEntries: Int = 0
)

data class ServicePrediction(
    val predictedDate: LocalDate? = null,
    val predictedSource: TriggerSource = TriggerSource.NONE,
    val estimatedDaysUntilDue: Long? = null,
    val averageDailyKm: Double? = null,
    val hasSufficientData: Boolean = false,
    val infoMessage: String? = null
)
