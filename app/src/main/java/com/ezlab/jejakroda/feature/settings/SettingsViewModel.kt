package com.ezlab.jejakroda.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.domain.model.AppPreferences
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.NotificationSetting
import com.ezlab.jejakroda.domain.model.ThemeMode
import com.ezlab.jejakroda.domain.repository.PreferencesRepository
import com.ezlab.jejakroda.domain.usecase.notification.EvaluateAndDispatchRemindersUseCase
import com.ezlab.jejakroda.domain.usecase.notification.ObserveNotificationSettingsUseCase
import com.ezlab.jejakroda.domain.usecase.notification.UpdateNotificationSettingsUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: AppPreferences = AppPreferences(),
    val notificationSetting: NotificationSetting = NotificationSetting()
)

sealed interface SettingsUiEffect {
    data class ShowMessage(val message: String) : SettingsUiEffect
}

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    observeNotificationSettingsUseCase: ObserveNotificationSettingsUseCase,
    private val updateNotificationSettingsUseCase: UpdateNotificationSettingsUseCase,
    private val evaluateAndDispatchRemindersUseCase: EvaluateAndDispatchRemindersUseCase
) : ViewModel() {

    private val _effects = Channel<SettingsUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.observePreferences(),
        observeNotificationSettingsUseCase()
    ) { prefs, notif ->
        SettingsUiState(preferences = prefs, notificationSetting = notif)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun onDistanceUnitSelected(unit: DistanceUnit) {
        viewModelScope.launch { preferencesRepository.setDistanceUnit(unit) }
    }

    fun onCurrencySelected(code: CurrencyCode) {
        viewModelScope.launch { preferencesRepository.setCurrencyCode(code) }
    }

    fun onUpdateNotificationSetting(transform: (NotificationSetting) -> NotificationSetting) {
        val updated = transform(uiState.value.notificationSetting)
        viewModelScope.launch {
            updateNotificationSettingsUseCase(updated)
        }
    }

    fun onRunNotificationCheckNow() {
        viewModelScope.launch {
            val count = evaluateAndDispatchRemindersUseCase()
            _effects.send(
                SettingsUiEffect.ShowMessage(
                    if (count > 0) "$count pengingat dikirim." else "Semua jadwal sudah diperiksa; belum ada notifikasi baru."
                )
            )
        }
    }
}
