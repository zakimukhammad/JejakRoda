package com.ezlab.jejakroda.feature.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.DocumentExpiryStatus
import com.ezlab.jejakroda.domain.model.EvaluatedMaintenanceSchedule
import com.ezlab.jejakroda.domain.model.EvaluatedVehicleDocument
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.repository.NotificationDispatcher
import com.ezlab.jejakroda.domain.usecase.document.ObserveEvaluatedDocumentsUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.ObserveEvaluatedMaintenanceUseCase
import com.ezlab.jejakroda.domain.usecase.notification.EvaluateAndDispatchRemindersUseCase
import com.ezlab.jejakroda.domain.usecase.notification.SnoozeReminderUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehiclesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReminderHubUiState(
    val isLoading: Boolean = true,
    val hasNotificationPermission: Boolean = true,
    val vehicles: List<Vehicle> = emptyList(),
    val selectedVehicleId: String? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val overdueItems: List<EvaluatedMaintenanceSchedule> = emptyList(),
    val dueItems: List<EvaluatedMaintenanceSchedule> = emptyList(),
    val approachingItems: List<EvaluatedMaintenanceSchedule> = emptyList(),
    val urgentDocuments: List<EvaluatedVehicleDocument> = emptyList()
) {
    val isAllHealthy: Boolean
        get() = overdueItems.isEmpty() &&
            dueItems.isEmpty() &&
            approachingItems.isEmpty() &&
            urgentDocuments.isEmpty()
}

sealed interface ReminderHubUiEffect {
    data class ShowMessage(val message: String) : ReminderHubUiEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderHubViewModel(
    observeVehiclesUseCase: ObserveVehiclesUseCase,
    private val observeEvaluatedMaintenanceUseCase: ObserveEvaluatedMaintenanceUseCase,
    private val observeEvaluatedDocumentsUseCase: ObserveEvaluatedDocumentsUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val notificationDispatcher: NotificationDispatcher,
    private val snoozeReminderUseCase: SnoozeReminderUseCase,
    private val evaluateAndDispatchRemindersUseCase: EvaluateAndDispatchRemindersUseCase
) : ViewModel() {

    private val selectedVehicleId = MutableStateFlow<String?>(null)
    private val permissionState = MutableStateFlow(notificationDispatcher.hasNotificationPermission())
    private val _effects = Channel<ReminderHubUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val evaluatedMaintenanceFlow = selectedVehicleId.flatMapLatest { id ->
        observeEvaluatedMaintenanceUseCase(id)
    }

    private val evaluatedDocumentsFlow = selectedVehicleId.flatMapLatest { id ->
        observeEvaluatedDocumentsUseCase(id)
    }

    val uiState: StateFlow<ReminderHubUiState> = combine(
        observeVehiclesUseCase(includeArchived = false),
        evaluatedMaintenanceFlow,
        evaluatedDocumentsFlow,
        combine(selectedVehicleId, observeAppPreferencesUseCase(), permissionState) { id, prefs, perm ->
            Triple(id, prefs, perm)
        }
    ) { vehicles, evaluated, documents, (selectedId, prefs, hasPerm) ->
        ReminderHubUiState(
            isLoading = false,
            hasNotificationPermission = hasPerm,
            vehicles = vehicles,
            selectedVehicleId = selectedId,
            distanceUnit = prefs.distanceUnit,
            overdueItems = evaluated.filter { it.evaluation.status == MaintenanceStatus.OVERDUE },
            dueItems = evaluated.filter { it.evaluation.status == MaintenanceStatus.DUE },
            approachingItems = evaluated.filter { it.evaluation.status == MaintenanceStatus.APPROACHING },
            urgentDocuments = documents.filter {
                it.document.isReminderEnabled && it.evaluation.status != DocumentExpiryStatus.ACTIVE
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReminderHubUiState()
    )

    fun refreshPermissionState() {
        permissionState.value = notificationDispatcher.hasNotificationPermission()
    }

    fun onVehicleFilterSelected(vehicleId: String?) {
        selectedVehicleId.value = vehicleId
    }

    fun onSnoozeItem(item: EvaluatedMaintenanceSchedule, days: Int = 3) {
        viewModelScope.launch {
            when (snoozeReminderUseCase(item.vehicle.id, item.schedule.id, days)) {
                is AppResult.Success -> _effects.send(
                    ReminderHubUiEffect.ShowMessage("Notifikasi ${item.schedule.customName} ditunda $days hari.")
                )
                is AppResult.Error -> _effects.send(
                    ReminderHubUiEffect.ShowMessage("Gagal menunda pengingat.")
                )
            }
        }
    }

    fun onSnoozeDocument(item: EvaluatedVehicleDocument, days: Int = 3) {
        viewModelScope.launch {
            when (snoozeReminderUseCase(item.vehicle.id, item.document.id, days)) {
                is AppResult.Success -> _effects.send(
                    ReminderHubUiEffect.ShowMessage("Pengingat ${item.document.title} ditunda $days hari.")
                )
                is AppResult.Error -> _effects.send(
                    ReminderHubUiEffect.ShowMessage("Gagal menunda pengingat dokumen.")
                )
            }
        }
    }

    fun onTriggerManualCheck() {
        viewModelScope.launch {
            val sent = evaluateAndDispatchRemindersUseCase()
            val msg = if (sent > 0) "$sent notifikasi pengingat dikirim." else "Tidak ada notifikasi baru untuk dikirim."
            _effects.send(ReminderHubUiEffect.ShowMessage(msg))
        }
    }
}
