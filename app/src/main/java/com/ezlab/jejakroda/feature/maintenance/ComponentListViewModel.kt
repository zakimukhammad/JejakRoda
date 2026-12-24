package com.ezlab.jejakroda.feature.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.EvaluatedMaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.maintenance.ApplyVehicleTemplatesUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.ObserveEvaluatedMaintenanceUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehicleDetailUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ComponentListUiState(
    val isLoading: Boolean = true,
    val vehicle: Vehicle? = null,
    val selectedStatusFilter: MaintenanceStatus? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val schedules: List<EvaluatedMaintenanceSchedule> = emptyList()
)

sealed interface ComponentListUiEffect {
    data class ShowMessage(val message: String) : ComponentListUiEffect
}

class ComponentListViewModel(
    private val vehicleId: String,
    observeVehicleDetailUseCase: ObserveVehicleDetailUseCase,
    observeEvaluatedMaintenanceUseCase: ObserveEvaluatedMaintenanceUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val applyVehicleTemplatesUseCase: ApplyVehicleTemplatesUseCase
) : ViewModel() {

    private val statusFilter = MutableStateFlow<MaintenanceStatus?>(null)
    private val _effects = Channel<ComponentListUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val uiState: StateFlow<ComponentListUiState> = combine(
        observeVehicleDetailUseCase(vehicleId),
        observeEvaluatedMaintenanceUseCase(vehicleId),
        statusFilter,
        observeAppPreferencesUseCase()
    ) { vehicle, evaluated, filter, prefs ->
        val filtered = if (filter == null) evaluated else evaluated.filter { it.evaluation.status == filter }
        ComponentListUiState(
            isLoading = false,
            vehicle = vehicle,
            selectedStatusFilter = filter,
            distanceUnit = prefs.distanceUnit,
            schedules = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ComponentListUiState()
    )

    fun onStatusFilterSelected(status: MaintenanceStatus?) {
        statusFilter.value = status
    }

    fun onApplyTemplates() {
        viewModelScope.launch {
            when (val res = applyVehicleTemplatesUseCase(vehicleId)) {
                is AppResult.Success -> _effects.send(
                    ComponentListUiEffect.ShowMessage("${res.data} template komponen perawatan diterapkan.")
                )
                is AppResult.Error -> _effects.send(
                    ComponentListUiEffect.ShowMessage("Gagal menerapkan template perawatan.")
                )
            }
        }
    }
}
