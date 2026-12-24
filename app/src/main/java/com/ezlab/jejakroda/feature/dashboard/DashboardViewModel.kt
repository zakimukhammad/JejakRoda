package com.ezlab.jejakroda.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehiclesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val isLoading: Boolean = true,
    val vehicles: List<Vehicle> = emptyList(),
    val selectedVehicleId: String? = null, // null = Semua Kendaraan
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val currencyCode: CurrencyCode = CurrencyCode.IDR,
    val overdueCount: Int = 0,
    val dueCount: Int = 0,
    val approachingCount: Int = 0,
    val normalCount: Int = 0,
    val monthlyExpenseAmount: Double = 0.0
) {
    val selectedVehicle: Vehicle?
        get() = selectedVehicleId?.let { id -> vehicles.firstOrNull { it.id == id } }
    val primaryOrFirstVehicle: Vehicle?
        get() = vehicles.firstOrNull { it.isPrimary } ?: vehicles.firstOrNull()
}

class DashboardViewModel(
    observeVehiclesUseCase: ObserveVehiclesUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase
) : ViewModel() {

    private val selectedVehicleId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DashboardUiState> = combine(
        observeVehiclesUseCase(includeArchived = false),
        observeAppPreferencesUseCase(),
        selectedVehicleId
    ) { vehicles, prefs, selectedId ->
        val validSelectedId = selectedId?.takeIf { id -> vehicles.any { it.id == id } }
        DashboardUiState(
            isLoading = false,
            vehicles = vehicles,
            selectedVehicleId = validSelectedId,
            distanceUnit = prefs.distanceUnit,
            currencyCode = prefs.currencyCode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    fun onSelectScope(vehicleId: String?) {
        selectedVehicleId.value = vehicleId
    }
}
