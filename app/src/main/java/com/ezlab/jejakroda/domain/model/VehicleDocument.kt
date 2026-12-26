package com.ezlab.jejakroda.domain.model

import java.time.LocalDate

enum class DocumentType {
    STNK,
    VEHICLE_TAX,
    INSURANCE,
    OTHER
}

enum class DocumentExpiryStatus(val severityRank: Int) {
    ACTIVE(0),
    EXPIRING_SOON(1),
    DUE_TODAY(2),
    EXPIRED(3)
}

data class VehicleDocument(
    val id: String,
    val vehicleId: String,
    val documentType: DocumentType,
    val title: String,
    val documentNumber: String? = null,
    val issueDate: LocalDate? = null,
    val expiryDate: LocalDate,
    val reminderDaysBefore: Int = 30,
    val isReminderEnabled: Boolean = true,
    val estimatedCost: Double? = null,
    val notes: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class DocumentEvaluation(
    val status: DocumentExpiryStatus,
    val remainingDays: Long
)

data class EvaluatedVehicleDocument(
    val vehicle: Vehicle,
    val document: VehicleDocument,
    val evaluation: DocumentEvaluation,
    val attachments: List<MediaAttachment> = emptyList()
)
