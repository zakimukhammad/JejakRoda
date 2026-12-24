package com.ezlab.jejakroda.domain.usecase.service

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.ServiceFilter
import com.ezlab.jejakroda.domain.model.ServiceFormInput
import com.ezlab.jejakroda.domain.model.ServicePeriodFilter
import com.ezlab.jejakroda.domain.model.ServiceRecord
import com.ezlab.jejakroda.domain.model.ServiceRecordItem
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import com.ezlab.jejakroda.domain.repository.ServiceRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class ServiceHistorySummary(
    val records: List<ServiceRecord>,
    val totalCost: Double
)

class ObserveServiceHistoryUseCase(
    private val serviceRepository: ServiceRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    operator fun invoke(filter: ServiceFilter = ServiceFilter()): Flow<ServiceHistorySummary> {
        return serviceRepository.observeServiceRecords(filter.vehicleId).map { all ->
            val today = dateTimeProvider.today()
            val queryLower = filter.query.trim().lowercase()

            val filtered = all.filter { record ->
                val matchesType = filter.serviceType == null || record.serviceType == filter.serviceType
                val matchesPeriod = when (filter.period) {
                    ServicePeriodFilter.ALL -> true
                    ServicePeriodFilter.THIS_MONTH ->
                        record.serviceDate.year == today.year && record.serviceDate.month == today.month
                    ServicePeriodFilter.THIS_YEAR ->
                        record.serviceDate.year == today.year
                }
                val matchesQuery = queryLower.isEmpty() ||
                    record.workshopName?.lowercase()?.contains(queryLower) == true ||
                    record.notes?.lowercase()?.contains(queryLower) == true ||
                    record.serviceType.name.lowercase().contains(queryLower) ||
                    record.items.any { it.itemNameSnapshot.lowercase().contains(queryLower) }

                matchesType && matchesPeriod && matchesQuery
            }

            ServiceHistorySummary(
                records = filtered,
                totalCost = filtered.sumOf { it.totalCost }
            )
        }
    }
}

class ObserveServiceDetailUseCase(
    private val serviceRepository: ServiceRepository
) {
    operator fun invoke(serviceRecordId: String): Flow<ServiceRecord?> =
        serviceRepository.observeServiceRecordById(serviceRecordId)
}

class ObserveMonthlyExpenseUseCase(
    private val serviceRepository: ServiceRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    operator fun invoke(vehicleId: String?): Flow<Double> {
        val today = dateTimeProvider.today()
        val startOfMonth = today.withDayOfMonth(1)
        val endOfMonth = today.withDayOfMonth(today.lengthOfMonth())
        return serviceRepository.observeMonthlyExpenseTotal(vehicleId, startOfMonth, endOfMonth)
    }
}

class SaveServiceRecordUseCase(
    private val vehicleRepository: VehicleRepository,
    private val serviceRepository: ServiceRepository,
    private val mediaStorageRepository: MediaStorageRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(
        existingRecordId: String? = null,
        input: ServiceFormInput,
        newReceiptPhotoUris: List<String> = emptyList(),
        newConditionPhotoUris: List<String> = emptyList(),
        removedAttachmentIds: List<String> = emptyList()
    ): AppResult<ServiceRecord> {
        val vehicle = vehicleRepository.getVehicleById(input.vehicleId)
            ?: return AppResult.Error(AppError.NotFound("Vehicle", input.vehicleId))

        if (input.odometerKm < 0.0) {
            return AppResult.Error(AppError.Validation("odometer", "Kilometer saat servis tidak boleh negatif."))
        }
        if (input.partsCost < 0.0 || input.laborCost < 0.0 || input.totalCost < 0.0) {
            return AppResult.Error(AppError.Validation("cost", "Biaya servis tidak boleh bernilai negatif."))
        }

        val existing = existingRecordId?.let { serviceRepository.getServiceRecordById(it) }
        val recordId = existing?.id ?: UUID.randomUUID().toString()
        val now = dateTimeProvider.nowMillis()

        // Kompresi & simpan foto baru (nota & kondisi)
        val savedAttachments = mutableListOf<MediaAttachment>()
        suspend fun processPhotos(uris: List<String>, ownerType: MediaOwnerType): AppResult<Unit> {
            for (uri in uris) {
                when (
                    val res = mediaStorageRepository.saveCompressedImage(
                        sourceUriString = uri,
                        vehicleId = input.vehicleId,
                        ownerType = ownerType,
                        ownerId = recordId
                    )
                ) {
                    is AppResult.Success -> savedAttachments += res.data
                    is AppResult.Error -> {
                        savedAttachments.forEach { mediaStorageRepository.deletePhysicalFile(it.relativePath) }
                        return res
                    }
                }
            }
            return AppResult.Success(Unit)
        }

        val receiptRes = processPhotos(newReceiptPhotoUris, MediaOwnerType.SERVICE_RECEIPT)
        if (receiptRes is AppResult.Error) return receiptRes
        val condRes = processPhotos(newConditionPhotoUris, MediaOwnerType.SERVICE_CONDITION)
        if (condRes is AppResult.Error) return condRes

        val cumulativeKm = if (input.odometerKm >= vehicle.currentOdometerKm) {
            vehicle.currentCumulativeKm + (input.odometerKm - vehicle.currentOdometerKm)
        } else {
            // Backdated service: gunakan angka odometer sebagai referensi historis tanpa menurunkan kendaraan
            input.odometerKm
        }

        val domainItems = input.items
            .filter { it.itemName.trim().isNotEmpty() }
            .map { item ->
                ServiceRecordItem(
                    id = UUID.randomUUID().toString(),
                    serviceRecordId = recordId,
                    itemType = item.itemType,
                    componentId = item.componentId,
                    scheduleId = item.scheduleId,
                    itemNameSnapshot = item.itemName.trim(),
                    quantity = 1.0,
                    unitCost = item.cost.coerceAtLeast(0.0),
                    subtotalCost = item.cost.coerceAtLeast(0.0),
                    didResetSchedule = item.didResetSchedule,
                    notes = item.notes?.trim()?.ifBlank { null }
                )
            }

        val record = ServiceRecord(
            id = recordId,
            vehicleId = input.vehicleId,
            serviceDate = input.serviceDate,
            odometerKm = input.odometerKm,
            cumulativeDistanceKm = cumulativeKm,
            serviceType = input.serviceType,
            workshopName = input.workshopName?.trim()?.ifBlank { null },
            partsCost = input.partsCost,
            laborCost = input.laborCost,
            totalCost = input.totalCost,
            notes = input.notes?.trim()?.ifBlank { null },
            items = domainItems,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )

        val saveResult = serviceRepository.saveServiceRecord(
            record = record,
            syncOdometer = input.syncOdometer && input.odometerKm > vehicle.currentOdometerKm,
            newAttachments = savedAttachments,
            removedAttachmentIds = removedAttachmentIds
        )

        if (saveResult is AppResult.Error) {
            savedAttachments.forEach { mediaStorageRepository.deletePhysicalFile(it.relativePath) }
        }
        return saveResult
    }
}

class DeleteServiceRecordUseCase(
    private val serviceRepository: ServiceRepository
) {
    suspend operator fun invoke(serviceRecordId: String): AppResult<Unit> =
        serviceRepository.deleteServiceRecord(serviceRecordId)
}
