package com.ezlab.jejakroda.feature.odometer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.OdometerInputMode
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.notification.EvaluateAndDispatchRemindersUseCase
import com.ezlab.jejakroda.domain.usecase.odometer.RecordOdometerUseCase
import com.ezlab.jejakroda.domain.usecase.odometer.ResetOdometerUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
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

data class RecordOdometerUiState(
    val isLoading: Boolean = true,
    val vehicles: List<Vehicle> = emptyList(),
    val selectedVehicle: Vehicle? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val inputMode: OdometerInputMode = OdometerInputMode.TOTAL_KM,
    val isResetMode: Boolean = false,
    val odometerText: String = "",
    val previousPanelText: String = "",
    val newPanelStartText: String = "0",
    val recordedDate: LocalDate = LocalDate.now(),
    val notes: String = "",
    val selectedPhotoUri: String? = null,
    val fieldError: String? = null,
    val showLowerValueSheet: Boolean = false,
    val isSubmitting: Boolean = false
)

sealed interface RecordOdometerUiEffect {
    data class Saved(val message: String) : RecordOdometerUiEffect
    data class OpenHistoryForCorrection(val vehicleId: String) : RecordOdometerUiEffect
    data class ShowError(val message: String) : RecordOdometerUiEffect
}

class RecordOdometerViewModel(
    private val initialVehicleId: String?,
    observeVehiclesUseCase: ObserveVehiclesUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val recordOdometerUseCase: RecordOdometerUseCase,
    private val resetOdometerUseCase: ResetOdometerUseCase,
    private val evaluateAndDispatchRemindersUseCase: EvaluateAndDispatchRemindersUseCase,
    private val dateTimeProvider: DateTimeProvider
) : ViewModel() {

    private data class FormDraft(
        val selectedVehicleId: String? = null,
        val inputMode: OdometerInputMode = OdometerInputMode.TOTAL_KM,
        val isResetMode: Boolean = false,
        val odometerText: String = "",
        val previousPanelText: String = "",
        val newPanelStartText: String = "0",
        val recordedDate: LocalDate,
        val notes: String = "",
        val selectedPhotoUri: String? = null,
        val fieldError: String? = null,
        val showLowerValueSheet: Boolean = false,
        val isSubmitting: Boolean = false
    )

    private val draft = MutableStateFlow(
        FormDraft(
            selectedVehicleId = initialVehicleId,
            recordedDate = dateTimeProvider.today()
        )
    )

    private val _effects = Channel<RecordOdometerUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val uiState: StateFlow<RecordOdometerUiState> = combine(
        observeVehiclesUseCase(includeArchived = false),
        observeAppPreferencesUseCase(),
        draft
    ) { vehicles, prefs, d ->
        val selected = d.selectedVehicleId?.let { id -> vehicles.firstOrNull { it.id == id } }
            ?: vehicles.firstOrNull { it.isPrimary }
            ?: vehicles.firstOrNull()
        RecordOdometerUiState(
            isLoading = false,
            vehicles = vehicles,
            selectedVehicle = selected,
            distanceUnit = prefs.distanceUnit,
            inputMode = d.inputMode,
            isResetMode = d.isResetMode,
            odometerText = d.odometerText,
            previousPanelText = d.previousPanelText,
            newPanelStartText = d.newPanelStartText,
            recordedDate = d.recordedDate,
            notes = d.notes,
            selectedPhotoUri = d.selectedPhotoUri,
            fieldError = d.fieldError,
            showLowerValueSheet = d.showLowerValueSheet,
            isSubmitting = d.isSubmitting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecordOdometerUiState(recordedDate = dateTimeProvider.today())
    )

    fun onVehicleSelected(vehicleId: String) {
        draft.update {
            it.copy(
                selectedVehicleId = vehicleId,
                inputMode = OdometerInputMode.TOTAL_KM,
                fieldError = null,
                showLowerValueSheet = false
            )
        }
    }

    fun onInputModeChanged(mode: OdometerInputMode) {
        draft.update { it.copy(inputMode = mode, fieldError = null) }
    }

    fun onOdometerTextChanged(value: String) {
        draft.update { it.copy(odometerText = value, fieldError = null) }
    }

    fun onPreviousPanelTextChanged(value: String) {
        draft.update { it.copy(previousPanelText = value, fieldError = null) }
    }

    fun onNewPanelStartTextChanged(value: String) {
        draft.update { it.copy(newPanelStartText = value, fieldError = null) }
    }

    fun onNotesChanged(value: String) {
        draft.update { it.copy(notes = value) }
    }

    fun onPhotoSelected(uriString: String) {
        draft.update { it.copy(selectedPhotoUri = uriString) }
    }

    fun onRemovePhoto() {
        draft.update { it.copy(selectedPhotoUri = null) }
    }

    fun onToggleResetMode(enabled: Boolean) {
        draft.update {
            it.copy(
                isResetMode = enabled,
                showLowerValueSheet = false,
                fieldError = null
            )
        }
    }

    fun onDismissLowerValueSheet() {
        draft.update { it.copy(showLowerValueSheet = false) }
    }

    fun onOpenHistoryForCorrection() {
        val vehicleId = uiState.value.selectedVehicle?.id ?: return
        draft.update { it.copy(showLowerValueSheet = false) }
        viewModelScope.launch {
            _effects.send(RecordOdometerUiEffect.OpenHistoryForCorrection(vehicleId))
        }
    }

    fun onSubmit() {
        val state = uiState.value
        val vehicle = state.selectedVehicle ?: return
        if (state.isSubmitting) return

        if (state.isResetMode) {
            submitReset(vehicle.id, state)
        } else {
            submitRegular(vehicle.id, state)
        }
    }

    private fun submitRegular(vehicleId: String, state: RecordOdometerUiState) {
        val parsed = state.odometerText.replace(',', '.').toDoubleOrNull()
        if (parsed == null) {
            draft.update { it.copy(fieldError = "Masukkan angka kilometer yang valid.") }
            return
        }

        viewModelScope.launch {
            draft.update { it.copy(isSubmitting = true, fieldError = null) }
            val result = recordOdometerUseCase(
                vehicleId = vehicleId,
                inputValueKm = parsed,
                inputMode = state.inputMode,
                recordedDate = state.recordedDate,
                notes = state.notes,
                photoSourceUri = state.selectedPhotoUri
            )
            draft.update { it.copy(isSubmitting = false) }

            when (result) {
                is AppResult.Success -> {
                    // Evaluasi ulang jadwal & picu notifikasi lokal instan bila komponen naik status
                    runCatching { evaluateAndDispatchRemindersUseCase(vehicleId) }
                    _effects.send(RecordOdometerUiEffect.Saved("Kilometer berhasil dicatat."))
                }
                is AppResult.Error -> {
                    val err = result.error
                    if (err is AppError.Validation && err.field == RecordOdometerUseCase.FIELD_ODOMETER_LOWER) {
                        draft.update { it.copy(showLowerValueSheet = true, fieldError = err.message) }
                    } else if (err is AppError.Validation) {
                        draft.update { it.copy(fieldError = err.message) }
                    } else {
                        _effects.send(RecordOdometerUiEffect.ShowError("Gagal menyimpan catatan odometer."))
                    }
                }
            }
        }
    }

    private fun submitReset(vehicleId: String, state: RecordOdometerUiState) {
        val newPanelStart = state.newPanelStartText.replace(',', '.').toDoubleOrNull()
        if (newPanelStart == null) {
            draft.update { it.copy(fieldError = "Masukkan angka awal panel speedometer baru.") }
            return
        }
        val prevPanel = state.previousPanelText.trim()
            .ifBlank { null }
            ?.replace(',', '.')
            ?.toDoubleOrNull()

        viewModelScope.launch {
            draft.update { it.copy(isSubmitting = true, fieldError = null) }
            val result = resetOdometerUseCase(
                vehicleId = vehicleId,
                previousPanelKm = prevPanel,
                newPanelStartKm = newPanelStart,
                recordedDate = state.recordedDate,
                notes = state.notes
            )
            draft.update { it.copy(isSubmitting = false) }

            when (result) {
                is AppResult.Success -> _effects.send(
                    RecordOdometerUiEffect.Saved("Reset/penggantian odometer berhasil dicatat. Jarak kumulatif tetap terjaga.")
                )
                is AppResult.Error -> {
                    val err = result.error
                    if (err is AppError.Validation) {
                        draft.update { it.copy(fieldError = err.message) }
                    } else {
                        _effects.send(RecordOdometerUiEffect.ShowError("Gagal mencatat reset odometer."))
                    }
                }
            }
        }
    }
}
