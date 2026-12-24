package com.ezlab.jejakroda.feature.vehicle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleType
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ArchiveVehicleUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.DeleteVehicleUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehiclesUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.SetPrimaryVehicleUseCase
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

data class VehicleListUiState(
    val isLoading: Boolean = true,
    val selectedTypeFilter: VehicleType? = null,
    val showArchived: Boolean = false,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val vehicles: List<Vehicle> = emptyList(),
    val deleteTarget: Vehicle? = null
)

sealed interface VehicleListUiEffect {
    data class ShowMessage(val message: String) : VehicleListUiEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
class VehicleListViewModel(
    private val observeVehiclesUseCase: ObserveVehiclesUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val setPrimaryVehicleUseCase: SetPrimaryVehicleUseCase,
    private val archiveVehicleUseCase: ArchiveVehicleUseCase,
    private val deleteVehicleUseCase: DeleteVehicleUseCase
) : ViewModel() {

    private val selectedTypeFilter = MutableStateFlow<VehicleType?>(null)
    private val showArchived = MutableStateFlow(false)
    private val deleteTarget = MutableStateFlow<Vehicle?>(null)

    private val _effects = Channel<VehicleListUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val vehiclesFlow = showArchived.flatMapLatest { includeArchived ->
        observeVehiclesUseCase(includeArchived)
    }

    val uiState: StateFlow<VehicleListUiState> = combine(
        vehiclesFlow,
        selectedTypeFilter,
        showArchived,
        observeAppPreferencesUseCase(),
        deleteTarget
    ) { vehicles, typeFilter, includeArchived, prefs, pendingDelete ->
        val filtered = if (typeFilter == null) {
            vehicles
        } else {
            vehicles.filter { it.vehicleType == typeFilter }
        }
        VehicleListUiState(
            isLoading = false,
            selectedTypeFilter = typeFilter,
            showArchived = includeArchived,
            distanceUnit = prefs.distanceUnit,
            vehicles = filtered,
            deleteTarget = pendingDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VehicleListUiState()
    )

    fun onFilterTypeSelected(type: VehicleType?) {
        selectedTypeFilter.value = type
    }

    fun onToggleShowArchived(show: Boolean) {
        showArchived.value = show
    }

    fun onSetPrimary(vehicle: Vehicle) {
        viewModelScope.launch {
            when (setPrimaryVehicleUseCase(vehicle.id)) {
                is AppResult.Success -> _effects.send(
                    VehicleListUiEffect.ShowMessage("${vehicle.name} ditetapkan sebagai kendaraan utama.")
                )
                is AppResult.Error -> _effects.send(
                    VehicleListUiEffect.ShowMessage("Gagal menetapkan kendaraan utama.")
                )
            }
        }
    }

    fun onToggleArchive(vehicle: Vehicle) {
        viewModelScope.launch {
            val newArchived = !vehicle.isArchived
            when (archiveVehicleUseCase(vehicle.id, newArchived)) {
                is AppResult.Success -> _effects.send(
                    VehicleListUiEffect.ShowMessage(
                        if (newArchived) "${vehicle.name} diarsipkan."
                        else "${vehicle.name} diaktifkan kembali."
                    )
                )
                is AppResult.Error -> _effects.send(
                    VehicleListUiEffect.ShowMessage("Gagal mengubah status arsip kendaraan.")
                )
            }
        }
    }

    fun onRequestDelete(vehicle: Vehicle) {
        deleteTarget.value = vehicle
    }

    fun onDismissDelete() {
        deleteTarget.value = null
    }

    fun onConfirmDelete() {
        val target = deleteTarget.value ?: return
        deleteTarget.value = null
        viewModelScope.launch {
            when (deleteVehicleUseCase(target.id)) {
                is AppResult.Success -> _effects.send(
                    VehicleListUiEffect.ShowMessage("${target.name} dan seluruh datanya telah dihapus.")
                )
                is AppResult.Error -> _effects.send(
                    VehicleListUiEffect.ShowMessage("Gagal menghapus kendaraan.")
                )
            }
        }
    }
}
