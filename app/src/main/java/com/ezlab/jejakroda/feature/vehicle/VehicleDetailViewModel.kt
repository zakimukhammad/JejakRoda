package com.ezlab.jejakroda.feature.vehicle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.ServiceFilter
import com.ezlab.jejakroda.domain.model.ServiceRecord
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.maintenance.ObserveEvaluatedMaintenanceUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.service.ObserveServiceHistoryUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ArchiveVehicleUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.DeleteVehicleUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehicleDetailUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.SetPrimaryVehicleUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VehicleDetailUiState(
    val isLoading: Boolean = true,
    val vehicle: Vehicle? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val currencyCode: CurrencyCode = CurrencyCode.IDR,
    val worstMaintenanceStatus: MaintenanceStatus = MaintenanceStatus.NORMAL,
    val componentCount: Int = 0,
    val recentServices: List<ServiceRecord> = emptyList(),
    val showDeleteDialog: Boolean = false
)

sealed interface VehicleDetailUiEffect {
    data object Deleted : VehicleDetailUiEffect
    data class ShowMessage(val message: String) : VehicleDetailUiEffect
}

class VehicleDetailViewModel(
    private val vehicleId: String,
    observeVehicleDetailUseCase: ObserveVehicleDetailUseCase,
    observeEvaluatedMaintenanceUseCase: ObserveEvaluatedMaintenanceUseCase,
    observeServiceHistoryUseCase: ObserveServiceHistoryUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val setPrimaryVehicleUseCase: SetPrimaryVehicleUseCase,
    private val archiveVehicleUseCase: ArchiveVehicleUseCase,
    private val deleteVehicleUseCase: DeleteVehicleUseCase
) : ViewModel() {

    private val showDeleteDialog = MutableStateFlow(false)

    private val _effects = Channel<VehicleDetailUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val uiState: StateFlow<VehicleDetailUiState> = combine(
        observeVehicleDetailUseCase(vehicleId),
        observeEvaluatedMaintenanceUseCase(vehicleId),
        observeServiceHistoryUseCase(ServiceFilter(vehicleId = vehicleId)),
        observeAppPreferencesUseCase(),
        showDeleteDialog
    ) { vehicle, evaluatedList, serviceSummary, prefs, deleteDialog ->
        val worst = evaluatedList.maxByOrNull { it.evaluation.status.severityRank }?.evaluation?.status
            ?: MaintenanceStatus.NORMAL
        VehicleDetailUiState(
            isLoading = false,
            vehicle = vehicle,
            distanceUnit = prefs.distanceUnit,
            currencyCode = prefs.currencyCode,
            worstMaintenanceStatus = worst,
            componentCount = evaluatedList.size,
            recentServices = serviceSummary.records.take(3),
            showDeleteDialog = deleteDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VehicleDetailUiState()
    )

    fun onSetPrimary() {
        viewModelScope.launch {
            when (setPrimaryVehicleUseCase(vehicleId)) {
                is AppResult.Success -> _effects.send(
                    VehicleDetailUiEffect.ShowMessage("Kendaraan ditetapkan sebagai utama.")
                )
                is AppResult.Error -> _effects.send(
                    VehicleDetailUiEffect.ShowMessage("Gagal menetapkan kendaraan utama.")
                )
            }
        }
    }

    fun onToggleArchive() {
        val current = uiState.value.vehicle ?: return
        viewModelScope.launch {
            val newArchived = !current.isArchived
            when (archiveVehicleUseCase(vehicleId, newArchived)) {
                is AppResult.Success -> _effects.send(
                    VehicleDetailUiEffect.ShowMessage(
                        if (newArchived) "Kendaraan diarsipkan." else "Kendaraan diaktifkan kembali."
                    )
                )
                is AppResult.Error -> _effects.send(
                    VehicleDetailUiEffect.ShowMessage("Gagal mengubah status arsip.")
                )
            }
        }
    }

    fun onRequestDelete() {
        showDeleteDialog.value = true
    }

    fun onDismissDelete() {
        showDeleteDialog.value = false
    }

    fun onConfirmDelete() {
        showDeleteDialog.value = false
        viewModelScope.launch {
            when (deleteVehicleUseCase(vehicleId)) {
                is AppResult.Success -> _effects.send(VehicleDetailUiEffect.Deleted)
                is AppResult.Error -> _effects.send(
                    VehicleDetailUiEffect.ShowMessage("Gagal menghapus kendaraan.")
                )
            }
        }
    }
}
