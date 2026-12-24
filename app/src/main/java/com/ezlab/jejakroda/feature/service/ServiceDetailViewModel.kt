package com.ezlab.jejakroda.feature.service

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ServiceRecord
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.service.DeleteServiceRecordUseCase
import com.ezlab.jejakroda.domain.usecase.service.ObserveServiceDetailUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehiclesUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ServiceDetailUiState(
    val isLoading: Boolean = true,
    val record: ServiceRecord? = null,
    val vehicle: Vehicle? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val currencyCode: CurrencyCode = CurrencyCode.IDR,
    val showDeleteDialog: Boolean = false
)

sealed interface ServiceDetailUiEffect {
    data object Deleted : ServiceDetailUiEffect
    data class ShowMessage(val message: String) : ServiceDetailUiEffect
}

class ServiceDetailViewModel(
    private val serviceRecordId: String,
    observeServiceDetailUseCase: ObserveServiceDetailUseCase,
    observeVehiclesUseCase: ObserveVehiclesUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val deleteServiceRecordUseCase: DeleteServiceRecordUseCase
) : ViewModel() {

    private val showDeleteDialog = MutableStateFlow(false)
    private val _effects = Channel<ServiceDetailUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val uiState: StateFlow<ServiceDetailUiState> = combine(
        observeServiceDetailUseCase(serviceRecordId),
        observeVehiclesUseCase(includeArchived = true),
        observeAppPreferencesUseCase(),
        showDeleteDialog
    ) { record, vehicles, prefs, deleteDialog ->
        ServiceDetailUiState(
            isLoading = false,
            record = record,
            vehicle = record?.let { r -> vehicles.firstOrNull { it.id == r.vehicleId } },
            distanceUnit = prefs.distanceUnit,
            currencyCode = prefs.currencyCode,
            showDeleteDialog = deleteDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ServiceDetailUiState()
    )

    fun onRequestDelete() {
        showDeleteDialog.value = true
    }

    fun onDismissDelete() {
        showDeleteDialog.value = false
    }

    fun onConfirmDelete() {
        showDeleteDialog.value = false
        viewModelScope.launch {
            when (deleteServiceRecordUseCase(serviceRecordId)) {
                is AppResult.Success -> _effects.send(ServiceDetailUiEffect.Deleted)
                is AppResult.Error -> _effects.send(
                    ServiceDetailUiEffect.ShowMessage("Gagal menghapus riwayat servis.")
                )
            }
        }
    }
}
