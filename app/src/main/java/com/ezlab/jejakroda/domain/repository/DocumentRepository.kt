package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.VehicleDocument
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface DocumentRepository {
    fun observeDocuments(vehicleId: String? = null): Flow<List<VehicleDocument>>
    fun observeDocumentAttachments(vehicleId: String? = null): Flow<List<MediaAttachment>>
    fun observeCountByVehicle(vehicleId: String): Flow<Int>
    suspend fun getDocumentById(id: String): VehicleDocument?

    suspend fun saveDocument(
        document: VehicleDocument,
        newAttachments: List<MediaAttachment> = emptyList(),
        removedAttachmentIds: List<String> = emptyList()
    ): AppResult<VehicleDocument>

    suspend fun renewDocument(
        documentId: String,
        newIssueDate: LocalDate,
        newExpiryDate: LocalDate,
        renewalCost: Double?,
        recordExpense: Boolean,
        notes: String?
    ): AppResult<VehicleDocument>

    suspend fun deleteDocument(documentId: String): AppResult<Unit>
}
