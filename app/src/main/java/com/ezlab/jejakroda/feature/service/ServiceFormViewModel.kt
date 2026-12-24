package com.ezlab.jejakroda.feature.service

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.ServiceFormInput
import com.ezlab.jejakroda.domain.model.ServiceItemInput
import com.ezlab.jejakroda.domain.model.ServiceItemType
import com.ezlab.jejakroda.domain.model.ServicePhotoItem
import com.ezlab.jejakroda.domain.model.ServiceType
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.repository.ServiceRepository
import com.ezlab.jejakroda.domain.usecase.service.SaveServiceRecordUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehiclesUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class EditableServiceItem(
    val localId: String = UUID.randomUUID().toString(),
    val name: String = "",
    val itemType: ServiceItemType = ServiceItemType.COMPONENT_REPLACEMENT,
    val costText: String = "",
    val notes: String = ""
)

data class ServiceFormUiState(
    val isLoading: Boolean = true,
    val isEditMode: Boolean = false,
    val vehicles: List<Vehicle> = emptyList(),
    val selectedVehicle: Vehicle? = null,
    val serviceDate: LocalDate = LocalDate.now(),
    val odometerText: String = "",
    val syncOdometer: Boolean = true,
    val serviceType: ServiceType = ServiceType.PERIODIC_SERVICE,
    val workshopName: String = "",
    val items: List<EditableServiceItem> = emptyList(),
    val partsCostText: String = "",
    val laborCostText: String = "",
    val notes: String = "",
    val existingPhotos: List<ServicePhotoItem> = emptyList(),
    val newReceiptUris: List<String> = emptyList(),
    val newConditionUris: List<String> = emptyList(),
    val odometerError: String? = null,
    val costError: String? = null,
    val isSubmitting: Boolean = false
) {
    val computedTotalCost: Double
        get() = (partsCostText.toDoubleOrNull() ?: 0.0) + (laborCostText.toDoubleOrNull() ?: 0.0)
}

sealed interface ServiceFormUiEffect {
    data class Saved(val serviceRecordId: String) : ServiceFormUiEffect
    data class ShowError(val message: String) : ServiceFormUiEffect
}

class ServiceFormViewModel(
    private val editRecordId: String?,
    private val initialVehicleId: String?,
    observeVehiclesUseCase: ObserveVehiclesUseCase,
    private val serviceRepository: ServiceRepository,
    private val saveServiceRecordUseCase: SaveServiceRecordUseCase,
    private val dateTimeProvider: DateTimeProvider
) : ViewModel() {

    private data class Draft(
        val isLoadingExisting: Boolean,
        val selectedVehicleId: String? = null,
        val serviceDate: LocalDate,
        val odometerText: String = "",
        val syncOdometer: Boolean = true,
        val serviceType: ServiceType = ServiceType.PERIODIC_SERVICE,
        val workshopName: String = "",
        val items: List<EditableServiceItem> = emptyList(),
        val partsCostText: String = "",
        val laborCostText: String = "",
        val notes: String = "",
        val existingPhotos: List<ServicePhotoItem> = emptyList(),
        val removedAttachmentIds: List<String> = emptyList(),
        val newReceiptUris: List<String> = emptyList(),
        val newConditionUris: List<String> = emptyList(),
        val odometerError: String? = null,
        val costError: String? = null,
        val isSubmitting: Boolean = false
    )

    private val draft = MutableStateFlow(
        Draft(
            isLoadingExisting = editRecordId != null,
            selectedVehicleId = initialVehicleId,
            serviceDate = dateTimeProvider.today()
        )
    )

    private val _effects = Channel<ServiceFormUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        if (editRecordId != null) {
            loadExisting(editRecordId)
        }
    }

    private fun loadExisting(recordId: String) {
        viewModelScope.launch {
            val record = serviceRepository.getServiceRecordById(recordId)
            if (record == null) {
                draft.update { it.copy(isLoadingExisting = false) }
                _effects.send(ServiceFormUiEffect.ShowError("Riwayat servis tidak ditemukan."))
                return@launch
            }
            draft.update {
                it.copy(
                    isLoadingExisting = false,
                    selectedVehicleId = record.vehicleId,
                    serviceDate = record.serviceDate,
                    odometerText = record.odometerKm.toLong().toString(),
                    syncOdometer = false,
                    serviceType = record.serviceType,
                    workshopName = record.workshopName.orEmpty(),
                    items = record.items.map { item ->
                        EditableServiceItem(
                            name = item.itemNameSnapshot,
                            itemType = item.itemType,
                            costText = if (item.subtotalCost > 0) item.subtotalCost.toLong().toString() else "",
                            notes = item.notes.orEmpty()
                        )
                    },
                    partsCostText = if (record.partsCost > 0) record.partsCost.toLong().toString() else "",
                    laborCostText = if (record.laborCost > 0) record.laborCost.toLong().toString() else "",
                    notes = record.notes.orEmpty(),
                    existingPhotos = record.photos
                )
            }
        }
    }

    val uiState: StateFlow<ServiceFormUiState> = combine(
        observeVehiclesUseCase(includeArchived = false),
        draft
    ) { vehicles, d ->
        val selected = d.selectedVehicleId?.let { id -> vehicles.firstOrNull { it.id == id } }
            ?: vehicles.firstOrNull { it.isPrimary }
            ?: vehicles.firstOrNull()
        val effectiveOdoText = if (d.odometerText.isEmpty() && editRecordId == null && selected != null) {
            selected.currentOdometerKm.toLong().toString()
        } else {
            d.odometerText
        }
        ServiceFormUiState(
            isLoading = d.isLoadingExisting,
            isEditMode = editRecordId != null,
            vehicles = vehicles,
            selectedVehicle = selected,
            serviceDate = d.serviceDate,
            odometerText = effectiveOdoText,
            syncOdometer = d.syncOdometer,
            serviceType = d.serviceType,
            workshopName = d.workshopName,
            items = d.items,
            partsCostText = d.partsCostText,
            laborCostText = d.laborCostText,
            notes = d.notes,
            existingPhotos = d.existingPhotos,
            newReceiptUris = d.newReceiptUris,
            newConditionUris = d.newConditionUris,
            odometerError = d.odometerError,
            costError = d.costError,
            isSubmitting = d.isSubmitting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ServiceFormUiState(serviceDate = dateTimeProvider.today())
    )

    fun onVehicleSelected(vehicleId: String) {
        draft.update { it.copy(selectedVehicleId = vehicleId, odometerText = "") }
    }

    fun onServiceDateChanged(date: LocalDate) = draft.update { it.copy(serviceDate = date) }
    fun onOdometerChanged(value: String) = draft.update { it.copy(odometerText = value, odometerError = null) }
    fun onSyncOdometerChanged(checked: Boolean) = draft.update { it.copy(syncOdometer = checked) }
    fun onServiceTypeChanged(type: ServiceType) = draft.update { it.copy(serviceType = type) }
    fun onWorkshopChanged(value: String) = draft.update { it.copy(workshopName = value) }
    fun onPartsCostChanged(value: String) = draft.update { it.copy(partsCostText = value, costError = null) }
    fun onLaborCostChanged(value: String) = draft.update { it.copy(laborCostText = value, costError = null) }
    fun onNotesChanged(value: String) = draft.update { it.copy(notes = value) }

    fun onAddItem() {
        draft.update { it.copy(items = it.items + EditableServiceItem()) }
    }

    fun onUpdateItem(updated: EditableServiceItem) {
        draft.update { current ->
            val newList = current.items.map { if (it.localId == updated.localId) updated else it }
            val sumItemCosts = newList.sumOf { it.costText.toDoubleOrNull() ?: 0.0 }
            val updatedParts = if (sumItemCosts > 0.0) sumItemCosts.toLong().toString() else current.partsCostText
            current.copy(items = newList, partsCostText = updatedParts)
        }
    }

    fun onRemoveItem(localId: String) {
        draft.update { current ->
            current.copy(items = current.items.filterNot { it.localId == localId })
        }
    }

    fun onAddReceiptPhoto(uri: String) =
        draft.update { it.copy(newReceiptUris = it.newReceiptUris + uri) }

    fun onAddConditionPhoto(uri: String) =
        draft.update { it.copy(newConditionUris = it.newConditionUris + uri) }

    fun onRemoveNewReceiptPhoto(uri: String) =
        draft.update { it.copy(newReceiptUris = it.newReceiptUris - uri) }

    fun onRemoveNewConditionPhoto(uri: String) =
        draft.update { it.copy(newConditionUris = it.newConditionUris - uri) }

    fun onRemoveExistingPhoto(attachmentId: String) {
        draft.update { current ->
            current.copy(
                existingPhotos = current.existingPhotos.filterNot { it.attachmentId == attachmentId },
                removedAttachmentIds = current.removedAttachmentIds + attachmentId
            )
        }
    }

    fun onSubmit() {
        val state = uiState.value
        val vehicle = state.selectedVehicle ?: return
        if (state.isSubmitting) return

        val odometerKm = state.odometerText.replace(',', '.').toDoubleOrNull()
        if (odometerKm == null || odometerKm < 0.0) {
            draft.update { it.copy(odometerError = "Masukkan kilometer saat servis yang valid.") }
            return
        }

        val partsCost = state.partsCostText.toDoubleOrNull() ?: 0.0
        val laborCost = state.laborCostText.toDoubleOrNull() ?: 0.0
        if (partsCost < 0.0 || laborCost < 0.0) {
            draft.update { it.copy(costError = "Biaya tidak boleh bernilai negatif.") }
            return
        }

        val itemInputs = state.items
            .filter { it.name.trim().isNotEmpty() }
            .map {
                ServiceItemInput(
                    itemName = it.name.trim(),
                    itemType = it.itemType,
                    cost = it.costText.toDoubleOrNull() ?: 0.0,
                    notes = it.notes
                )
            }

        val formInput = ServiceFormInput(
            vehicleId = vehicle.id,
            serviceDate = state.serviceDate,
            odometerKm = odometerKm,
            serviceType = state.serviceType,
            workshopName = state.workshopName,
            partsCost = partsCost,
            laborCost = laborCost,
            totalCost = partsCost + laborCost,
            notes = state.notes,
            items = itemInputs,
            syncOdometer = state.syncOdometer
        )

        viewModelScope.launch {
            draft.update { it.copy(isSubmitting = true) }
            val result = saveServiceRecordUseCase(
                existingRecordId = editRecordId,
                input = formInput,
                newReceiptPhotoUris = state.newReceiptUris,
                newConditionPhotoUris = state.newConditionUris,
                removedAttachmentIds = draft.value.removedAttachmentIds
            )
            draft.update { it.copy(isSubmitting = false) }

            when (result) {
                is AppResult.Success -> _effects.send(ServiceFormUiEffect.Saved(result.data.id))
                is AppResult.Error -> {
                    val msg = when (val err = result.error) {
                        is AppError.Validation -> err.message
                        is AppError.Storage -> err.message
                        else -> "Gagal menyimpan riwayat servis."
                    }
                    _effects.send(ServiceFormUiEffect.ShowError(msg))
                }
            }
        }
    }
}
