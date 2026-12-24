package com.ezlab.jejakroda.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.EvaluatedMaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.ServiceFilter
import com.ezlab.jejakroda.domain.model.ServiceRecord
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.maintenance.ObserveEvaluatedMaintenanceUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.service.ObserveMonthlyExpenseUseCase
import com.ezlab.jejakroda.domain.usecase.service.ObserveServiceHistoryUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehiclesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val isLoading: Boolean = true,
    val vehicles: List<Vehicle> = emptyList(),
    val selectedVehicleId: String? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val currencyCode: CurrencyCode = CurrencyCode.IDR,
    val overdueCount: Int = 0,
    val dueCount: Int = 0,
    val approachingCount: Int = 0,
    val normalCount: Int = 0,
    val urgentReminders: List<EvaluatedMaintenanceSchedule> = emptyList(),
    val monthlyExpenseAmount: Double = 0.0,
    val recentServices: List<ServiceRecord> = emptyList()
) {
    val selectedVehicle: Vehicle?
        get() = selectedVehicleId?.let { id -> vehicles.firstOrNull { it.id == id } }
    val primaryOrFirstVehicle: Vehicle?
        get() = vehicles.firstOrNull { it.isPrimary } ?: vehicles.firstOrNull()
}

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    observeVehiclesUseCase: ObserveVehiclesUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val observeEvaluatedMaintenanceUseCase: ObserveEvaluatedMaintenanceUseCase,
    private val observeMonthlyExpenseUseCase: ObserveMonthlyExpenseUseCase,
    private val observeServiceHistoryUseCase: ObserveServiceHistoryUseCase
) : ViewModel() {

    private val selectedVehicleId = MutableStateFlow<String?>(null)

    private val maintenanceFlow = selectedVehicleId.flatMapLatest { id ->
        observeEvaluatedMaintenanceUseCase(id)
    }

    private val monthlyExpenseFlow = selectedVehicleId.flatMapLatest { id ->
        observeMonthlyExpenseUseCase(id)
    }

    private val recentServicesFlow = selectedVehicleId.flatMapLatest { id ->
        observeServiceHistoryUseCase(ServiceFilter(vehicleId = id))
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        combine(
            observeVehiclesUseCase(includeArchived = false),
            observeAppPreferencesUseCase(),
            selectedVehicleId
        ) { vehicles, prefs, selectedId -> Triple(vehicles, prefs, selectedId) },
        maintenanceFlow,
        monthlyExpenseFlow,
        recentServicesFlow
    ) { (vehicles, prefs, selectedId), evaluatedList, monthlyExpense, serviceSummary ->
        val validSelectedId = selectedId?.takeIf { id -> vehicles.any { it.id == id } }
        val urgent = evaluatedList
            .filter { it.evaluation.status != MaintenanceStatus.NORMAL }
            .take(3)

        DashboardUiState(
            isLoading = false,
            vehicles = vehicles,
            selectedVehicleId = validSelectedId,
            distanceUnit = prefs.distanceUnit,
            currencyCode = prefs.currencyCode,
            overdueCount = evaluatedList.count { it.evaluation.status == MaintenanceStatus.OVERDUE },
            dueCount = evaluatedList.count { it.evaluation.status == MaintenanceStatus.DUE },
            approachingCount = evaluatedList.count { it.evaluation.status == MaintenanceStatus.APPROACHING },
            normalCount = evaluatedList.count { it.evaluation.status == MaintenanceStatus.NORMAL },
            urgentReminders = urgent,
            monthlyExpenseAmount = monthlyExpense,
            recentServices = serviceSummary.records.take(3)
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
