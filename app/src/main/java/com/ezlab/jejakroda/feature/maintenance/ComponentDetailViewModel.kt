package com.ezlab.jejakroda.feature.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.maintenance.ServicePredictionEngine
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.EvaluatedMaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceLog
import com.ezlab.jejakroda.domain.model.ServicePrediction
import com.ezlab.jejakroda.domain.repository.OdometerRepository
import com.ezlab.jejakroda.domain.usecase.maintenance.DeleteMaintenanceScheduleUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.MarkComponentReplacedUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.ObserveScheduleDetailUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.ToggleScheduleReminderUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuickReplaceSheetState(
    val odometerText: String,
    val costText: String = "",
    val conditionStatus: ConditionStatus = ConditionStatus.GOOD,
    val notes: String = "",
    val errorText: String? = null,
    val isSubmitting: Boolean = false
)

data class ComponentDetailUiState(
    val isLoading: Boolean = true,
    val evaluated: EvaluatedMaintenanceSchedule? = null,
    val prediction: ServicePrediction? = null,
    val historyLogs: List<MaintenanceLog> = emptyList(),
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val currencyCode: CurrencyCode = CurrencyCode.IDR,
    val quickReplaceSheet: QuickReplaceSheetState? = null,
    val showDeleteDialog: Boolean = false
)

sealed interface ComponentDetailUiEffect {
    data object Deleted : ComponentDetailUiEffect
    data class ShowMessage(val message: String) : ComponentDetailUiEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
class ComponentDetailViewModel(
    private val scheduleId: String,
    observeScheduleDetailUseCase: ObserveScheduleDetailUseCase,
    private val odometerRepository: OdometerRepository,
    private val servicePredictionEngine: ServicePredictionEngine,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val markComponentReplacedUseCase: MarkComponentReplacedUseCase,
    private val toggleScheduleReminderUseCase: ToggleScheduleReminderUseCase,
    private val deleteMaintenanceScheduleUseCase: DeleteMaintenanceScheduleUseCase,
    private val dateTimeProvider: DateTimeProvider
) : ViewModel() {

    private val quickReplaceSheet = MutableStateFlow<QuickReplaceSheetState?>(null)
    private val showDeleteDialog = MutableStateFlow(false)
    private val _effects = Channel<ComponentDetailUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val detailWithPredictionFlow = observeScheduleDetailUseCase(scheduleId).flatMapLatest { snapshot ->
        val vehicleId = snapshot.evaluated?.vehicle?.id
        if (vehicleId == null) {
            flowOf(snapshot to null)
        } else {
            odometerRepository.observeOdometerLogs(vehicleId).combine(flowOf(snapshot)) { logsDesc, snap ->
                val pred = snap.evaluated?.let { evaluated ->
                    servicePredictionEngine.predict(
                        evaluated = evaluated,
                        odometerLogsAsc = logsDesc.asReversed(),
                        today = dateTimeProvider.today()
                    )
                }
                snap to pred
            }
        }
    }

    val uiState: StateFlow<ComponentDetailUiState> = combine(
        detailWithPredictionFlow,
        observeAppPreferencesUseCase(),
        quickReplaceSheet,
        showDeleteDialog
    ) { (snapshot, prediction), prefs, sheet, delDialog ->
        ComponentDetailUiState(
            isLoading = false,
            evaluated = snapshot.evaluated,
            prediction = prediction,
            historyLogs = snapshot.historyLogs,
            distanceUnit = prefs.distanceUnit,
            currencyCode = prefs.currencyCode,
            quickReplaceSheet = sheet,
            showDeleteDialog = delDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ComponentDetailUiState()
    )

    fun onToggleReminder(enabled: Boolean) {
        viewModelScope.launch {
            toggleScheduleReminderUseCase(scheduleId, enabled)
        }
    }

    fun onOpenQuickReplace() {
        val currentKm = uiState.value.evaluated?.vehicle?.currentOdometerKm?.toLong()?.toString() ?: "0"
        quickReplaceSheet.value = QuickReplaceSheetState(odometerText = currentKm)
    }

    fun onQuickReplaceKmChanged(value: String) = quickReplaceSheet.update { it?.copy(odometerText = value, errorText = null) }
    fun onQuickReplaceCostChanged(value: String) = quickReplaceSheet.update { it?.copy(costText = value, errorText = null) }
    fun onQuickReplaceConditionChanged(status: ConditionStatus) = quickReplaceSheet.update { it?.copy(conditionStatus = status) }
    fun onQuickReplaceNotesChanged(value: String) = quickReplaceSheet.update { it?.copy(notes = value) }
    fun onDismissQuickReplace() { quickReplaceSheet.value = null }

    fun onConfirmQuickReplace() {
        val sheet = quickReplaceSheet.value ?: return
        val evaluated = uiState.value.evaluated ?: return
        val km = sheet.odometerText.replace(',', '.').toDoubleOrNull()
        if (km == null || km < 0.0) {
            quickReplaceSheet.update { it?.copy(errorText = "Masukkan angka kilometer yang valid.") }
            return
        }
        val cost = sheet.costText.toDoubleOrNull() ?: 0.0

        viewModelScope.launch {
            quickReplaceSheet.update { it?.copy(isSubmitting = true) }
            val result = markComponentReplacedUseCase(
                vehicleId = evaluated.vehicle.id,
                scheduleId = scheduleId,
                performedDate = dateTimeProvider.today(),
                odometerKm = km,
                cost = cost,
                conditionResult = sheet.conditionStatus,
                notes = sheet.notes
            )
            when (result) {
                is AppResult.Success -> {
                    quickReplaceSheet.value = null
                    _effects.send(ComponentDetailUiEffect.ShowMessage("Penggantian komponen dicatat & jadwal diperbarui."))
                }
                is AppResult.Error -> {
                    val msg = (result.error as? AppError.Validation)?.message ?: "Gagal mencatat penggantian."
                    quickReplaceSheet.update { it?.copy(isSubmitting = false, errorText = msg) }
                }
            }
        }
    }

    fun onRequestDelete() { showDeleteDialog.value = true }
    fun onDismissDelete() { showDeleteDialog.value = false }

    fun onConfirmDelete() {
        showDeleteDialog.value = false
        viewModelScope.launch {
            when (deleteMaintenanceScheduleUseCase(scheduleId)) {
                is AppResult.Success -> _effects.send(ComponentDetailUiEffect.Deleted)
                is AppResult.Error -> _effects.send(ComponentDetailUiEffect.ShowMessage("Gagal menghapus jadwal."))
            }
        }
    }
}
