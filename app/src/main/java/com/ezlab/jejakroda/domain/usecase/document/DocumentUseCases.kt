package com.ezlab.jejakroda.domain.usecase.document

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.maintenance.DocumentExpiryEvaluator
import com.ezlab.jejakroda.domain.model.DocumentType
import com.ezlab.jejakroda.domain.model.EvaluatedVehicleDocument
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.VehicleDocument
import com.ezlab.jejakroda.domain.repository.DocumentRepository
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.util.UUID

class ObserveEvaluatedDocumentsUseCase(
    private val vehicleRepository: VehicleRepository,
    private val documentRepository: DocumentRepository,
    private val evaluator: DocumentExpiryEvaluator,
    private val dateTimeProvider: DateTimeProvider
) {
    operator fun invoke(vehicleId: String? = null): Flow<List<EvaluatedVehicleDocument>> {
        return combine(
            vehicleRepository.observeVehicles(includeArchived = false),
            documentRepository.observeDocuments(vehicleId),
            documentRepository.observeDocumentAttachments(vehicleId)
        ) { vehicles, documents, attachments ->
            val today = dateTimeProvider.today()
            val vehicleById = vehicles.associateBy { it.id }
            val attachmentsByDoc = attachments.groupBy { it.ownerId }

            documents.mapNotNull { doc ->
                val vehicle = vehicleById[doc.vehicleId] ?: return@mapNotNull null
                EvaluatedVehicleDocument(
                    vehicle = vehicle,
                    document = doc,
                    evaluation = evaluator.evaluate(doc, today),
                    attachments = attachmentsByDoc[doc.id].orEmpty()
                )
            }.sortedWith(
                compareByDescending<EvaluatedVehicleDocument> { it.evaluation.status.severityRank }
                    .thenBy { it.evaluation.remainingDays }
            )
        }
    }
}

class SaveDocumentUseCase(
    private val documentRepository: DocumentRepository,
    private val mediaStorageRepository: MediaStorageRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(
        existingId: String?,
        vehicleId: String,
        documentType: DocumentType,
        title: String,
        documentNumber: String?,
        issueDate: LocalDate?,
        expiryDate: LocalDate,
        reminderDaysBefore: Int,
        isReminderEnabled: Boolean,
        estimatedCost: Double?,
        notes: String?,
        newPhotoUriStrings: List<String> = emptyList(),
        removedAttachmentIds: List<String> = emptyList()
    ): AppResult<VehicleDocument> {
        val cleanTitle = title.trim()
        if (vehicleId.isBlank()) {
            return AppResult.Error(AppError.Validation("vehicleId", "Kendaraan wajib dipilih."))
        }
        if (cleanTitle.isEmpty()) {
            return AppResult.Error(AppError.Validation("title", "Nama dokumen wajib diisi."))
        }
        if (issueDate != null && expiryDate.isBefore(issueDate)) {
            return AppResult.Error(
                AppError.Validation("expiryDate", "Tanggal kedaluwarsa tidak boleh lebih awal dari tanggal terbit.")
            )
        }
        if (reminderDaysBefore < 0 || reminderDaysBefore > 365) {
            return AppResult.Error(
                AppError.Validation("reminderDaysBefore", "Pengingat sebelum kedaluwarsa harus antara 0 sampai 365 hari.")
            )
        }
        if (estimatedCost != null && estimatedCost < 0.0) {
            return AppResult.Error(AppError.Validation("estimatedCost", "Estimasi biaya tidak boleh negatif."))
        }

        val existing = existingId?.let { documentRepository.getDocumentById(it) }
        val docId = existing?.id ?: UUID.randomUUID().toString()
        val now = dateTimeProvider.nowMillis()

        val savedAttachments = mutableListOf<MediaAttachment>()
        for (uri in newPhotoUriStrings) {
            when (val res = mediaStorageRepository.saveCompressedImage(
                sourceUriString = uri,
                vehicleId = vehicleId,
                ownerType = MediaOwnerType.DOCUMENT_PHOTO,
                ownerId = docId
            )) {
                is AppResult.Success -> savedAttachments.add(res.data)
                is AppResult.Error -> return res
            }
        }

        val doc = VehicleDocument(
            id = docId,
            vehicleId = vehicleId,
            documentType = documentType,
            title = cleanTitle,
            documentNumber = documentNumber?.trim()?.takeIf { it.isNotEmpty() },
            issueDate = issueDate,
            expiryDate = expiryDate,
            reminderDaysBefore = reminderDaysBefore,
            isReminderEnabled = isReminderEnabled,
            estimatedCost = estimatedCost,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        return documentRepository.saveDocument(
            document = doc,
            newAttachments = savedAttachments,
            removedAttachmentIds = removedAttachmentIds
        )
    }
}

class RenewDocumentUseCase(
    private val documentRepository: DocumentRepository
) {
    suspend operator fun invoke(
        documentId: String,
        newIssueDate: LocalDate,
        newExpiryDate: LocalDate,
        renewalCost: Double?,
        recordExpense: Boolean,
        notes: String?
    ): AppResult<VehicleDocument> {
        if (!newExpiryDate.isAfter(newIssueDate)) {
            return AppResult.Error(
                AppError.Validation("newExpiryDate", "Tanggal kedaluwarsa baru harus setelah tanggal perpanjangan.")
            )
        }
        if (renewalCost != null && renewalCost < 0.0) {
            return AppResult.Error(AppError.Validation("renewalCost", "Biaya perpanjangan tidak boleh negatif."))
        }
        if (recordExpense && (renewalCost == null || renewalCost <= 0.0)) {
            return AppResult.Error(
                AppError.Validation("renewalCost", "Isi biaya perpanjangan lebih dari 0 untuk mencatat otomatis ke Pengeluaran.")
            )
        }
        return documentRepository.renewDocument(
            documentId = documentId,
            newIssueDate = newIssueDate,
            newExpiryDate = newExpiryDate,
            renewalCost = renewalCost,
            recordExpense = recordExpense,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() }
        )
    }
}

class DeleteDocumentUseCase(
    private val documentRepository: DocumentRepository
) {
    suspend operator fun invoke(documentId: String): AppResult<Unit> =
        documentRepository.deleteDocument(documentId)
}
