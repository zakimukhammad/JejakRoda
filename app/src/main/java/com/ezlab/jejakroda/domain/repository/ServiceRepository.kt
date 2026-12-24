package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.ServiceRecord
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface ServiceRepository {
    fun observeServiceRecords(vehicleId: String? = null): Flow<List<ServiceRecord>>
    fun observeServiceRecordById(serviceRecordId: String): Flow<ServiceRecord?>
    suspend fun getServiceRecordById(serviceRecordId: String): ServiceRecord?
    fun observeMonthlyExpenseTotal(
        vehicleId: String?,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<Double>

    suspend fun saveServiceRecord(
        record: ServiceRecord,
        syncOdometer: Boolean,
        newAttachments: List<MediaAttachment>,
        removedAttachmentIds: List<String>
    ): AppResult<ServiceRecord>

    suspend fun deleteServiceRecord(serviceRecordId: String): AppResult<Unit>
}
