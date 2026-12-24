package com.ezlab.jejakroda.domain.model

import java.time.LocalDate

enum class MediaOwnerType {
    VEHICLE_PHOTO,
    ODOMETER_PHOTO,
    SERVICE_RECEIPT,
    SERVICE_CONDITION,
    SERVICE_OTHER,
    DOCUMENT_PHOTO,
    CHECKLIST_PHOTO,
    EXPENSE_RECEIPT
}

data class MediaAttachment(
    val id: String,
    val vehicleId: String,
    val ownerType: MediaOwnerType,
    val ownerId: String,
    val relativePath: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val sha256Hash: String?,
    val createdAt: Long
)

data class Vehicle(
    val id: String,
    val name: String,
    val vehicleType: VehicleType,
    val brand: String,
    val model: String,
    val manufactureYear: Int,
    val licensePlate: String? = null,
    val vinNumber: String? = null,
    val engineNumber: String? = null,
    val photoAttachmentId: String? = null,
    val photoAbsolutePath: String? = null,
    val purchaseDate: LocalDate? = null,
    val initialOdometerKm: Double,
    val currentOdometerKm: Double,
    val currentCumulativeKm: Double,
    val isPrimary: Boolean = false,
    val isArchived: Boolean = false,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

data class VehicleFormInput(
    val name: String,
    val vehicleType: VehicleType,
    val brand: String,
    val model: String,
    val manufactureYear: Int?,
    val licensePlate: String?,
    val vinNumber: String?,
    val engineNumber: String?,
    val purchaseDate: LocalDate?,
    val initialOdometerKm: Double?,
    val isPrimary: Boolean,
    val notes: String?
)
