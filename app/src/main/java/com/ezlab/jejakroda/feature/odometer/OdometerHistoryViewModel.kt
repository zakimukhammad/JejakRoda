package com.ezlab.jejakroda.feature.odometer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.OdometerLog
import com.ezlab.jejakroda.domain.model.OdometerMetrics
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.odometer.CorrectOdometerUseCase
import com.ezlab.jejakroda.domain.usecase.odometer.DeleteOdometerLogUseCase
import com.ezlab.jejakroda.domain.usecase.odometer.ObserveOdometerHistoryUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehicleDetailUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OdometerCorrectionDialogState(
    val log: OdometerLog,
    val newKmText: String,
    val reason: String = "",
    val errorText: String? = null
)

data class OdometerHistoryUiState(
    val isLoading: Boolean = true,
    val vehicle: Vehicle? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val logsDesc: List<OdometerLog> = emptyList(),
    val metrics: OdometerMetrics = OdometerMetrics(),
    val correctionDialog: OdometerCorrectionDialogState? = null,
    val deleteTarget: OdometerLog? = null
)

sealed interface OdometerHistoryUiEffect {
    data class ShowMessage(val message: String) : OdometerHistoryUiEffect
}

class OdometerHistoryViewModel(
    private val vehicleId: String,
    observeVehicleDetailUseCase: ObserveVehicleDetailUseCase,
    observeOdometerHistoryUseCase: ObserveOdometerHistoryUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val correctOdometerUseCase: CorrectOdometerUseCase,
    private val deleteOdometerLogUseCase: DeleteOdometerLogUseCase
) : ViewModel() {

    private val correctionDialog = MutableStateFlow<OdometerCorrectionDialogState?>(null)
    private val deleteTarget = MutableStateFlow<OdometerLog?>(null)

    private val _effects = Channel<OdometerHistoryUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val uiState: StateFlow<OdometerHistoryUiState> = combine(
        observeVehicleDetailUseCase(vehicleId),
        observeOdometerHistoryUseCase(vehicleId),
        observeAppPreferencesUseCase(),
        correctionDialog,
        deleteTarget
    ) { vehicle, history, prefs, corrDialog, delTarget ->
        OdometerHistoryUiState(
            isLoading = false,
            vehicle = vehicle,
            distanceUnit = prefs.distanceUnit,
            logsDesc = history.logsDesc,
            metrics = history.metrics,
            correctionDialog = corrDialog,
            deleteTarget = delTarget
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OdometerHistoryUiState()
    )

    fun onOpenCorrection(log: OdometerLog) {
        correctionDialog.value = OdometerCorrectionDialogState(
            log = log,
            newKmText = log.odometerKm.toLong().toString()
        )
    }

    fun onCorrectionKmChanged(value: String) {
        correctionDialog.update { it?.copy(newKmText = value, errorText = null) }
    }

    fun onCorrectionReasonChanged(value: String) {
        correctionDialog.update { it?.copy(reason = value, errorText = null) }
    }

    fun onDismissCorrection() {
        correctionDialog.value = null
    }

    fun onConfirmCorrection() {
        val state = correctionDialog.value ?: return
        val newKm = state.newKmText.replace(',', '.').toDoubleOrNull()
        if (newKm == null) {
            correctionDialog.update { it?.copy(errorText = "Masukkan angka kilometer yang valid.") }
            return
        }
        viewModelScope.launch {
            when (
                val result = correctOdometerUseCase(
                    vehicleId = vehicleId,
                    logId = state.log.id,
                    newOdometerKm = newKm,
                    reason = state.reason
                )
            ) {
                is AppResult.Success -> {
                    correctionDialog.value = null
                    _effects.send(OdometerHistoryUiEffect.ShowMessage("Catatan odometer dikoreksi dan histori dihitung ulang."))
                }
                is AppResult.Error -> {
                    val msg = (result.error as? AppError.Validation)?.message
                        ?: "Gagal mengoreksi catatan odometer."
                    correctionDialog.update { it?.copy(errorText = msg) }
                }
            }
        }
    }

    fun onRequestDelete(log: OdometerLog) {
        deleteTarget.value = log
    }

    fun onDismissDelete() {
        deleteTarget.value = null
    }

    fun onConfirmDelete() {
        val target = deleteTarget.value ?: return
        deleteTarget.value = null
        viewModelScope.launch {
            when (val result = deleteOdometerLogUseCase(vehicleId, target.id)) {
                is AppResult.Success -> _effects.send(
                    OdometerHistoryUiEffect.ShowMessage("Catatan odometer dihapus.")
                )
                is AppResult.Error -> {
                    val msg = (result.error as? AppError.Validation)?.message
                        ?: "Gagal menghapus catatan odometer."
                    _effects.send(OdometerHistoryUiEffect.ShowMessage(msg))
                }
            }
        }
    }
}
