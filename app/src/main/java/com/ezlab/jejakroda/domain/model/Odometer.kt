package com.ezlab.jejakroda.domain.model

import java.time.LocalDate

enum class OdometerInputMode {
    TOTAL_KM,
    ADD_DISTANCE
}

data class OdometerLog(
    val id: String,
    val vehicleId: String,
    val odometerKm: Double,
    val cumulativeDistanceKm: Double,
    val deltaKm: Double,
    val entryType: OdometerEntryType,
    val previousPanelKm: Double? = null,
    val recordedDate: LocalDate,
    val recordedAt: Long,
    val notes: String? = null,
    val photoAttachmentId: String? = null,
    val photoAbsolutePath: String? = null,
    val sourceReferenceId: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

data class OdometerMetrics(
    val currentOdometerKm: Double = 0.0,
    val currentCumulativeKm: Double = 0.0,
    val distanceSinceLastServiceKm: Double? = null,
    val averageDailyKm: Double? = null,
    val averageMonthlyKm: Double? = null,
    val totalEntries: Int = 0
)
