package com.ezlab.jejakroda.feature.checklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.userMessage
import com.ezlab.jejakroda.domain.model.ChecklistType
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleChecklist
import com.ezlab.jejakroda.domain.usecase.checklist.ChecklistDraftItem
import com.ezlab.jejakroda.domain.usecase.checklist.DeleteChecklistUseCase
import com.ezlab.jejakroda.domain.usecase.checklist.ObserveChecklistsUseCase
import com.ezlab.jejakroda.domain.usecase.checklist.SaveChecklistSessionUseCase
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

data class ChecklistUiState(
    val isLoading: Boolean = true,
    val vehicle: Vehicle? = null,
    val checklists: List<VehicleChecklist> = emptyList(),
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val today: LocalDate = LocalDate.now()
)

sealed interface ChecklistUiEffect {
    data class ShowMessage(val message: String) : ChecklistUiEffect
}

class ChecklistViewModel(
    private val vehicleId: String,
    observeVehicleDetailUseCase: ObserveVehicleDetailUseCase,
    observeChecklistsUseCase: ObserveChecklistsUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val saveChecklistSessionUseCase: SaveChecklistSessionUseCase,
    private val deleteChecklistUseCase: DeleteChecklistUseCase,
    private val dateTimeProvider: DateTimeProvider
) : ViewModel() {

    private val _effects = Channel<ChecklistUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val uiState: StateFlow<ChecklistUiState> = combine(
        observeVehicleDetailUseCase(vehicleId),
        observeChecklistsUseCase(vehicleId),
        observeAppPreferencesUseCase()
    ) { vehicle, checklists, prefs ->
        ChecklistUiState(
            isLoading = false,
            vehicle = vehicle,
            checklists = checklists,
            distanceUnit = prefs.distanceUnit,
            today = dateTimeProvider.today()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChecklistUiState(today = dateTimeProvider.today())
    )

    fun onSaveChecklist(
        title: String,
        checklistType: ChecklistType,
        checkedDate: LocalDate,
        odometerKm: Double?,
        notes: String?,
        items: List<ChecklistDraftItem>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            when (val res = saveChecklistSessionUseCase(
                vehicleId = vehicleId,
                title = title,
                checklistType = checklistType,
                checkedDate = checkedDate,
                odometerKm = odometerKm,
                notes = notes,
                draftItems = items
            )) {
                is AppResult.Success -> {
                    onSuccess()
                    _effects.send(ChecklistUiEffect.ShowMessage("Hasil pemeriksaan berhasil disimpan."))
                }
                is AppResult.Error -> _effects.send(ChecklistUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }

    fun onDeleteChecklist(checklistId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = deleteChecklistUseCase(checklistId)) {
                is AppResult.Success -> {
                    onSuccess()
                    _effects.send(ChecklistUiEffect.ShowMessage("Riwayat pemeriksaan dihapus."))
                }
                is AppResult.Error -> _effects.send(ChecklistUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }
}
