package com.ezlab.jejakroda.domain.model

import java.time.LocalDate

enum class ServiceItemType {
    COMPONENT_REPLACEMENT,
    INSPECTION,
    REPAIR_TASK
}

enum class ExpenseSourceType {
    MANUAL,
    SERVICE_RECORD,
    FUEL_LOG,
    DOCUMENT_RENEWAL
}

data class ServiceRecordItem(
    val id: String,
    val serviceRecordId: String,
    val itemType: ServiceItemType,
    val componentId: String? = null,
    val scheduleId: String? = null,
    val itemNameSnapshot: String,
    val quantity: Double = 1.0,
    val unitCost: Double = 0.0,
    val subtotalCost: Double = 0.0,
    val didResetSchedule: Boolean = false,
    val notes: String? = null
)

data class ServicePhotoItem(
    val attachmentId: String,
    val absolutePath: String,
    val ownerType: MediaOwnerType
)

data class ServiceRecord(
    val id: String,
    val vehicleId: String,
    val serviceDate: LocalDate,
    val odometerKm: Double,
    val cumulativeDistanceKm: Double,
    val serviceType: ServiceType,
    val workshopName: String? = null,
    val partsCost: Double = 0.0,
    val laborCost: Double = 0.0,
    val totalCost: Double = 0.0,
    val notes: String? = null,
    val items: List<ServiceRecordItem> = emptyList(),
    val photos: List<ServicePhotoItem> = emptyList(),
    val createdAt: Long,
    val updatedAt: Long
)

data class ServiceItemInput(
    val itemName: String,
    val itemType: ServiceItemType = ServiceItemType.COMPONENT_REPLACEMENT,
    val componentId: String? = null,
    val scheduleId: String? = null,
    val cost: Double = 0.0,
    val didResetSchedule: Boolean = false,
    val notes: String? = null
)

data class ServiceFormInput(
    val vehicleId: String,
    val serviceDate: LocalDate,
    val odometerKm: Double,
    val serviceType: ServiceType,
    val workshopName: String? = null,
    val partsCost: Double = 0.0,
    val laborCost: Double = 0.0,
    val totalCost: Double = 0.0,
    val notes: String? = null,
    val items: List<ServiceItemInput> = emptyList(),
    val syncOdometer: Boolean = true
)

enum class ServicePeriodFilter {
    ALL,
    THIS_MONTH,
    THIS_YEAR
}

data class ServiceFilter(
    val vehicleId: String? = null,
    val serviceType: ServiceType? = null,
    val period: ServicePeriodFilter = ServicePeriodFilter.ALL,
    val query: String = ""
)
