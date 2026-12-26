package com.ezlab.jejakroda.feature.document

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.userMessage
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DocumentExpiryStatus
import com.ezlab.jejakroda.domain.model.DocumentType
import com.ezlab.jejakroda.domain.model.EvaluatedVehicleDocument
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.document.DeleteDocumentUseCase
import com.ezlab.jejakroda.domain.usecase.document.ObserveEvaluatedDocumentsUseCase
import com.ezlab.jejakroda.domain.usecase.document.RenewDocumentUseCase
import com.ezlab.jejakroda.domain.usecase.document.SaveDocumentUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehiclesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DocumentUiState(
    val isLoading: Boolean = true,
    val lockedVehicleId: String? = null,
    val selectedVehicleId: String? = null,
    val vehicles: List<Vehicle> = emptyList(),
    val documents: List<EvaluatedVehicleDocument> = emptyList(),
    val activeCount: Int = 0,
    val expiringCount: Int = 0,
    val expiredCount: Int = 0,
    val currencyCode: CurrencyCode = CurrencyCode.IDR,
    val today: LocalDate = LocalDate.now()
)

sealed interface DocumentUiEffect {
    data class ShowMessage(val message: String) : DocumentUiEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentViewModel(
    private val initialVehicleId: String?,
    observeVehiclesUseCase: ObserveVehiclesUseCase,
    private val observeEvaluatedDocumentsUseCase: ObserveEvaluatedDocumentsUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val saveDocumentUseCase: SaveDocumentUseCase,
    private val renewDocumentUseCase: RenewDocumentUseCase,
    private val deleteDocumentUseCase: DeleteDocumentUseCase,
    private val dateTimeProvider: DateTimeProvider
) : ViewModel() {

    private val selectedVehicleId = MutableStateFlow(initialVehicleId)
    private val _effects = Channel<DocumentUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val documentsFlow = selectedVehicleId.flatMapLatest { id ->
        observeEvaluatedDocumentsUseCase(id)
    }

    val uiState: StateFlow<DocumentUiState> = combine(
        observeVehiclesUseCase(includeArchived = false),
        documentsFlow,
        selectedVehicleId,
        observeAppPreferencesUseCase()
    ) { vehicles, docs, vehicleId, prefs ->
        DocumentUiState(
            isLoading = false,
            lockedVehicleId = initialVehicleId,
            selectedVehicleId = vehicleId,
            vehicles = vehicles,
            documents = docs,
            activeCount = docs.count { it.evaluation.status == DocumentExpiryStatus.ACTIVE },
            expiringCount = docs.count {
                it.evaluation.status == DocumentExpiryStatus.EXPIRING_SOON ||
                    it.evaluation.status == DocumentExpiryStatus.DUE_TODAY
            },
            expiredCount = docs.count { it.evaluation.status == DocumentExpiryStatus.EXPIRED },
            currencyCode = prefs.currencyCode,
            today = dateTimeProvider.today()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DocumentUiState(
            lockedVehicleId = initialVehicleId,
            selectedVehicleId = initialVehicleId,
            today = dateTimeProvider.today()
        )
    )

    fun onVehicleFilterSelected(vehicleId: String?) {
        if (initialVehicleId != null) return
        selectedVehicleId.value = vehicleId
    }

    fun onSaveDocument(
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
        newPhotoUris: List<String>,
        removedAttachmentIds: List<String>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            when (val res = saveDocumentUseCase(
                existingId = existingId,
                vehicleId = vehicleId,
                documentType = documentType,
                title = title,
                documentNumber = documentNumber,
                issueDate = issueDate,
                expiryDate = expiryDate,
                reminderDaysBefore = reminderDaysBefore,
                isReminderEnabled = isReminderEnabled,
                estimatedCost = estimatedCost,
                notes = notes,
                newPhotoUriStrings = newPhotoUris,
                removedAttachmentIds = removedAttachmentIds
            )) {
                is AppResult.Success -> {
                    onSuccess()
                    _effects.send(
                        DocumentUiEffect.ShowMessage(
                            if (existingId == null) "Dokumen berhasil ditambahkan." else "Dokumen berhasil diperbarui."
                        )
                    )
                }
                is AppResult.Error -> _effects.send(DocumentUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }

    fun onRenewDocument(
        documentId: String,
        newIssueDate: LocalDate,
        newExpiryDate: LocalDate,
        renewalCost: Double?,
        recordExpense: Boolean,
        notes: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            when (val res = renewDocumentUseCase(
                documentId = documentId,
                newIssueDate = newIssueDate,
                newExpiryDate = newExpiryDate,
                renewalCost = renewalCost,
                recordExpense = recordExpense,
                notes = notes
            )) {
                is AppResult.Success -> {
                    onSuccess()
                    val msg = if (recordExpense) {
                        "Dokumen diperpanjang & biaya tercatat otomatis ke Pengeluaran."
                    } else {
                        "Masa berlaku dokumen berhasil diperpanjang."
                    }
                    _effects.send(DocumentUiEffect.ShowMessage(msg))
                }
                is AppResult.Error -> _effects.send(DocumentUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }

    fun onDeleteDocument(documentId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = deleteDocumentUseCase(documentId)) {
                is AppResult.Success -> {
                    onSuccess()
                    _effects.send(DocumentUiEffect.ShowMessage("Dokumen dihapus."))
                }
                is AppResult.Error -> _effects.send(DocumentUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }
}
