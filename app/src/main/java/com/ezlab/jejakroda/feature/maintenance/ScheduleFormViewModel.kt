package com.ezlab.jejakroda.feature.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import com.ezlab.jejakroda.domain.repository.MaintenanceRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import com.ezlab.jejakroda.domain.usecase.maintenance.SaveMaintenanceScheduleUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ScheduleFormUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val name: String = "",
    val trackingMode: MaintenanceTrackingMode = MaintenanceTrackingMode.KM_AND_TIME,
    val intervalKmText: String = "5000",
    val intervalMonthsText: String = "6",
    val intervalDaysText: String = "",
    val lastDoneKmText: String = "",
    val lastDoneDate: LocalDate = LocalDate.now(),
    val warningPercentText: String = "",
    val reminderBeforeKmText: String = "",
    val reminderBeforeDaysText: String = "",
    val isReminderEnabled: Boolean = true,
    val notes: String = "",
    val nameError: String? = null,
    val intervalKmError: String? = null,
    val intervalTimeError: String? = null,
    val isSubmitting: Boolean = false
)

sealed interface ScheduleFormUiEffect {
    data object Saved : ScheduleFormUiEffect
    data class ShowError(val message: String) : ScheduleFormUiEffect
}

class ScheduleFormViewModel(
    private val vehicleId: String,
    private val scheduleId: String?,
    private val vehicleRepository: VehicleRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val saveMaintenanceScheduleUseCase: SaveMaintenanceScheduleUseCase,
    private val dateTimeProvider: DateTimeProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ScheduleFormUiState(
            isEditMode = scheduleId != null,
            isLoading = true,
            lastDoneDate = dateTimeProvider.today()
        )
    )
    val uiState: StateFlow<ScheduleFormUiState> = _uiState.asStateFlow()

    private val _effects = Channel<ScheduleFormUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val vehicle = vehicleRepository.getVehicleById(vehicleId)
            if (scheduleId != null) {
                val existing = maintenanceRepository.getScheduleById(scheduleId)
                if (existing != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            name = existing.customName,
                            trackingMode = existing.trackingMode,
                            intervalKmText = existing.intervalKm?.toLong()?.toString().orEmpty(),
                            intervalMonthsText = existing.intervalMonths?.toString().orEmpty(),
                            intervalDaysText = existing.intervalDays?.toString().orEmpty(),
                            lastDoneKmText = existing.lastDoneOdometerKm?.toLong()?.toString().orEmpty(),
                            lastDoneDate = existing.lastDoneDate ?: dateTimeProvider.today(),
                            warningPercentText = existing.warningThresholdPercent?.let { p -> (p * 100).toInt().toString() }.orEmpty(),
                            reminderBeforeKmText = existing.reminderBeforeKm?.toLong()?.toString().orEmpty(),
                            reminderBeforeDaysText = existing.reminderBeforeDays?.toString().orEmpty(),
                            isReminderEnabled = existing.isReminderEnabled,
                            notes = existing.notes.orEmpty()
                        )
                    }
                    return@launch
                }
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    lastDoneKmText = vehicle?.currentOdometerKm?.toLong()?.toString() ?: "0"
                )
            }
        }
    }

    fun onNameChanged(v: String) = _uiState.update { it.copy(name = v, nameError = null) }
    fun onModeChanged(mode: MaintenanceTrackingMode) =
        _uiState.update { it.copy(trackingMode = mode, intervalKmError = null, intervalTimeError = null) }
    fun onIntervalKmChanged(v: String) = _uiState.update { it.copy(intervalKmText = v, intervalKmError = null) }
    fun onIntervalMonthsChanged(v: String) = _uiState.update { it.copy(intervalMonthsText = v, intervalTimeError = null) }
    fun onIntervalDaysChanged(v: String) = _uiState.update { it.copy(intervalDaysText = v, intervalTimeError = null) }
    fun onLastDoneKmChanged(v: String) = _uiState.update { it.copy(lastDoneKmText = v) }
    fun onWarningPercentChanged(v: String) = _uiState.update { it.copy(warningPercentText = v.take(2)) }
    fun onReminderBeforeKmChanged(v: String) = _uiState.update { it.copy(reminderBeforeKmText = v) }
    fun onReminderBeforeDaysChanged(v: String) = _uiState.update { it.copy(reminderBeforeDaysText = v) }
    fun onReminderEnabledChanged(enabled: Boolean) = _uiState.update { it.copy(isReminderEnabled = enabled) }
    fun onNotesChanged(v: String) = _uiState.update { it.copy(notes = v) }

    fun onSubmit() {
        val state = _uiState.value
        if (state.isSubmitting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = saveMaintenanceScheduleUseCase(
                existingScheduleId = scheduleId,
                vehicleId = vehicleId,
                componentId = null,
                customName = state.name,
                trackingMode = state.trackingMode,
                intervalKm = state.intervalKmText.toDoubleOrNull(),
                intervalMonths = state.intervalMonthsText.toIntOrNull(),
                intervalDays = state.intervalDaysText.toIntOrNull(),
                lastDoneOdometerKm = state.lastDoneKmText.toDoubleOrNull(),
                lastDoneDate = state.lastDoneDate,
                warningPercent = state.warningPercentText.toIntOrNull()?.let { it / 100.0 },
                reminderBeforeKm = state.reminderBeforeKmText.toDoubleOrNull(),
                reminderBeforeDays = state.reminderBeforeDaysText.toIntOrNull(),
                isReminderEnabled = state.isReminderEnabled,
                notes = state.notes
            )
            _uiState.update { it.copy(isSubmitting = false) }

            when (result) {
                is AppResult.Success -> _effects.send(ScheduleFormUiEffect.Saved)
                is AppResult.Error -> {
                    val err = result.error
                    if (err is AppError.Validation) {
                        when (err.field) {
                            "name" -> _uiState.update { it.copy(nameError = err.message) }
                            "intervalKm" -> _uiState.update { it.copy(intervalKmError = err.message) }
                            "intervalTime" -> _uiState.update { it.copy(intervalTimeError = err.message) }
                            else -> _effects.send(ScheduleFormUiEffect.ShowError(err.message))
                        }
                    } else {
                        _effects.send(ScheduleFormUiEffect.ShowError("Gagal menyimpan jadwal perawatan."))
                    }
                }
            }
        }
    }
}
