package com.ezlab.jejakroda.feature.service

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ServiceFilter
import com.ezlab.jejakroda.domain.model.ServicePeriodFilter
import com.ezlab.jejakroda.domain.model.ServiceRecord
import com.ezlab.jejakroda.domain.model.ServiceType
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.service.ObserveServiceHistoryUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehiclesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class ServiceHistoryUiState(
    val isLoading: Boolean = true,
    val vehicles: List<Vehicle> = emptyList(),
    val vehicleNamesById: Map<String, String> = emptyMap(),
    val filter: ServiceFilter = ServiceFilter(),
    val records: List<ServiceRecord> = emptyList(),
    val totalCost: Double = 0.0,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val currencyCode: CurrencyCode = CurrencyCode.IDR
)

@OptIn(ExperimentalCoroutinesApi::class)
class ServiceHistoryViewModel(
    initialVehicleId: String?,
    observeVehiclesUseCase: ObserveVehiclesUseCase,
    private val observeServiceHistoryUseCase: ObserveServiceHistoryUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase
) : ViewModel() {

    private val filterFlow = MutableStateFlow(ServiceFilter(vehicleId = initialVehicleId))

    private val summaryFlow = filterFlow.flatMapLatest { filter ->
        observeServiceHistoryUseCase(filter)
    }

    val uiState: StateFlow<ServiceHistoryUiState> = combine(
        observeVehiclesUseCase(includeArchived = true),
        summaryFlow,
        filterFlow,
        observeAppPreferencesUseCase()
    ) { vehicles, summary, filter, prefs ->
        ServiceHistoryUiState(
            isLoading = false,
            vehicles = vehicles.filter { !it.isArchived },
            vehicleNamesById = vehicles.associate { it.id to it.name },
            filter = filter,
            records = summary.records,
            totalCost = summary.totalCost,
            distanceUnit = prefs.distanceUnit,
            currencyCode = prefs.currencyCode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ServiceHistoryUiState()
    )

    fun onQueryChanged(query: String) {
        filterFlow.update { it.copy(query = query) }
    }

    fun onVehicleFilterChanged(vehicleId: String?) {
        filterFlow.update { it.copy(vehicleId = vehicleId) }
    }

    fun onServiceTypeFilterChanged(type: ServiceType?) {
        filterFlow.update { it.copy(serviceType = type) }
    }

    fun onPeriodFilterChanged(period: ServicePeriodFilter) {
        filterFlow.update { it.copy(period = period) }
    }
}
