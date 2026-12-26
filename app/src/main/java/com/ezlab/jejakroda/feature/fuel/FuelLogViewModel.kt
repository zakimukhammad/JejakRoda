package com.ezlab.jejakroda.feature.fuel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.userMessage
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.FuelLog
import com.ezlab.jejakroda.domain.model.FuelSummary
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.fuel.DeleteFuelLogUseCase
import com.ezlab.jejakroda.domain.usecase.fuel.ObserveFuelLogsUseCase
import com.ezlab.jejakroda.domain.usecase.fuel.SaveFuelLogUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehicleDetailUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class FuelLogUiState(
    val isLoading: Boolean = true,
    val vehicle: Vehicle? = null,
    val logsDesc: List<FuelLog> = emptyList(),
    val summary: FuelSummary = FuelSummary(),
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val currencyCode: CurrencyCode = CurrencyCode.IDR,
    val today: LocalDate = LocalDate.now()
)

sealed interface FuelLogUiEffect {
    data class ShowMessage(val message: String) : FuelLogUiEffect
}

class FuelLogViewModel(
    private val vehicleId: String,
    observeVehicleDetailUseCase: ObserveVehicleDetailUseCase,
    observeFuelLogsUseCase: ObserveFuelLogsUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val saveFuelLogUseCase: SaveFuelLogUseCase,
    private val deleteFuelLogUseCase: DeleteFuelLogUseCase,
    private val dateTimeProvider: DateTimeProvider
) : ViewModel() {

    private val _effects = Channel<FuelLogUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val uiState: StateFlow<FuelLogUiState> = combine(
        observeVehicleDetailUseCase(vehicleId),
        observeFuelLogsUseCase(vehicleId),
        observeAppPreferencesUseCase()
    ) { vehicle, data, prefs ->
        FuelLogUiState(
            isLoading = false,
            vehicle = vehicle,
            logsDesc = data.logsDesc,
            summary = data.summary,
            distanceUnit = prefs.distanceUnit,
            currencyCode = prefs.currencyCode,
            today = dateTimeProvider.today()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FuelLogUiState(today = dateTimeProvider.today())
    )

    fun onSaveFuelLog(
        existingId: String?,
        refuelDate: LocalDate,
        odometerKm: Double,
        volumeLiters: Double,
        pricePerLiter: Double,
        totalCost: Double,
        fuelType: String,
        isFullTank: Boolean,
        isMissedPrevious: Boolean,
        syncOdometer: Boolean,
        recordExpense: Boolean,
        notes: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            when (val res = saveFuelLogUseCase(
                existingId = existingId,
                vehicleId = vehicleId,
                refuelDate = refuelDate,
                odometerKm = odometerKm,
                volumeLiters = volumeLiters,
                pricePerLiter = pricePerLiter,
                totalCost = totalCost,
                fuelType = fuelType,
                isFullTank = isFullTank,
                isMissedPrevious = isMissedPrevious,
                syncOdometer = syncOdometer,
                recordExpense = recordExpense,
                notes = notes
            )) {
                is AppResult.Success -> {
                    onSuccess()
                    _effects.send(
                        FuelLogUiEffect.ShowMessage(
                            if (existingId == null) "Pengisian BBM dicatat & efisiensi diperbarui." else "Catatan BBM diperbarui."
                        )
                    )
                }
                is AppResult.Error -> _effects.send(FuelLogUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }

    fun onDeleteFuelLog(fuelLogId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = deleteFuelLogUseCase(fuelLogId)) {
                is AppResult.Success -> {
                    onSuccess()
                    _effects.send(FuelLogUiEffect.ShowMessage("Catatan BBM dihapus & efisiensi dihitung ulang."))
                }
                is AppResult.Error -> _effects.send(FuelLogUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }
}
