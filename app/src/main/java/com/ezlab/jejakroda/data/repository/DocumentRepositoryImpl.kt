package com.ezlab.jejakroda.data.repository

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.data.local.dao.DocumentDao
import com.ezlab.jejakroda.data.local.dao.ExpenseCategoryDao
import com.ezlab.jejakroda.data.local.dao.ExpenseDao
import com.ezlab.jejakroda.data.local.dao.MediaAttachmentDao
import com.ezlab.jejakroda.data.local.dao.NotificationDispatchLogDao
import com.ezlab.jejakroda.data.local.database.TransactionRunner
import com.ezlab.jejakroda.data.local.entity.ExpenseEntity
import com.ezlab.jejakroda.data.mapper.toDomain
import com.ezlab.jejakroda.data.mapper.toEntity
import com.ezlab.jejakroda.domain.model.DocumentType
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.VehicleDocument
import com.ezlab.jejakroda.domain.repository.DocumentRepository
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

class DocumentRepositoryImpl(
    private val documentDao: DocumentDao,
    private val expenseDao: ExpenseDao,
    private val expenseCategoryDao: ExpenseCategoryDao,
    private val mediaAttachmentDao: MediaAttachmentDao,
    private val notificationDispatchLogDao: NotificationDispatchLogDao,
    private val mediaStorageRepository: MediaStorageRepository,
    private val transactionRunner: TransactionRunner,
    private val dateTimeProvider: DateTimeProvider,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) : DocumentRepository {

    override fun observeDocuments(vehicleId: String?): Flow<List<VehicleDocument>> {
        return documentDao.observeDocuments(vehicleId).map { list -> list.map { it.toDomain() } }
    }

    override fun observeDocumentAttachments(vehicleId: String?): Flow<List<MediaAttachment>> {
        return mediaAttachmentDao.observeByOwnerType(MediaOwnerType.DOCUMENT_PHOTO, vehicleId)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun observeCountByVehicle(vehicleId: String): Flow<Int> =
        documentDao.observeCountByVehicle(vehicleId)

    override suspend fun getDocumentById(id: String): VehicleDocument? =
        withContext(dispatchers.io) {
            documentDao.getById(id)?.toDomain()
        }

    override suspend fun saveDocument(
        document: VehicleDocument,
        newAttachments: List<MediaAttachment>,
        removedAttachmentIds: List<String>
    ): AppResult<VehicleDocument> = withContext(dispatchers.io) {
        try {
            val pathsToDelete = mutableListOf<String>()
            transactionRunner.runInTransaction {
                documentDao.upsert(document.toEntity())
                removedAttachmentIds.forEach { attId ->
                    mediaAttachmentDao.getById(attId)?.let { att ->
                        pathsToDelete.add(att.relativePath)
                        mediaAttachmentDao.deleteById(attId)
                    }
                }
                newAttachments.forEach { att ->
                    mediaAttachmentDao.insert(att.toEntity())
                }
                // Reset log notifikasi target jika masa berlaku berubah
                notificationDispatchLogDao.deleteByTarget(document.id)
            }
            pathsToDelete.forEach { path -> mediaStorageRepository.deletePhysicalFile(path) }
            AppResult.Success(document)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal menyimpan dokumen kendaraan", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    override suspend fun renewDocument(
        documentId: String,
        newIssueDate: LocalDate,
        newExpiryDate: LocalDate,
        renewalCost: Double?,
        recordExpense: Boolean,
        notes: String?
    ): AppResult<VehicleDocument> = withContext(dispatchers.io) {
        try {
            val updated = transactionRunner.runInTransaction {
                val existing = documentDao.getById(documentId)
                    ?: throw IllegalArgumentException("Dokumen tidak ditemukan.")
                val now = dateTimeProvider.nowMillis()
                val renewed = existing.copy(
                    issueDate = newIssueDate,
                    expiryDate = newExpiryDate,
                    estimatedCost = renewalCost ?: existing.estimatedCost,
                    notes = notes ?: existing.notes,
                    updatedAt = now
                )
                documentDao.upsert(renewed)
                notificationDispatchLogDao.deleteByTarget(documentId)

                if (recordExpense && renewalCost != null && renewalCost > 0.0) {
                    val categoryCode = when (existing.documentType) {
                        DocumentType.VEHICLE_TAX, DocumentType.STNK -> "TAX"
                        DocumentType.INSURANCE -> "INSURANCE"
                        DocumentType.OTHER -> "ADMINISTRATION"
                    }
                    val category = expenseCategoryDao.getByCode(categoryCode)
                        ?: expenseCategoryDao.getByCode("OTHER")
                    if (category != null) {
                        expenseDao.upsert(
                            ExpenseEntity(
                                id = UUID.randomUUID().toString(),
                                vehicleId = existing.vehicleId,
                                categoryId = category.id,
                                sourceType = ExpenseSourceType.DOCUMENT_RENEWAL,
                                serviceRecordId = null,
                                documentId = existing.id,
                                title = "Perpanjangan ${existing.title}",
                                amount = renewalCost,
                                expenseDate = newIssueDate,
                                notes = notes ?: existing.documentNumber?.let { "No. Dokumen: $it" },
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                    }
                }
                renewed.toDomain()
            }
            AppResult.Success(updated)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal memperpanjang dokumen kendaraan", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    override suspend fun deleteDocument(documentId: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                val pathsToDelete = mutableListOf<String>()
                transactionRunner.runInTransaction {
                    val attachments = mediaAttachmentDao.getByOwner(
                        MediaOwnerType.DOCUMENT_PHOTO,
                        documentId
                    )
                    pathsToDelete.addAll(attachments.map { it.relativePath })
                    mediaAttachmentDao.deleteByOwner(MediaOwnerType.DOCUMENT_PHOTO, documentId)
                    notificationDispatchLogDao.deleteByTarget(documentId)
                    documentDao.deleteById(documentId)
                }
                pathsToDelete.forEach { path -> mediaStorageRepository.deletePhysicalFile(path) }
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menghapus dokumen kendaraan", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    companion object {
        private const val TAG = "DocumentRepositoryImpl"
    }
}
