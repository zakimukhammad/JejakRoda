package com.ezlab.jejakroda.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.domain.model.ThemeMode
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.UpdateThemeModeUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FoundationSettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

class FoundationSettingsViewModel(
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val updateThemeModeUseCase: UpdateThemeModeUseCase
) : ViewModel() {

    val uiState: StateFlow<FoundationSettingsUiState> = observeAppPreferencesUseCase()
        .map { FoundationSettingsUiState(themeMode = it.themeMode) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FoundationSettingsUiState()
        )

    fun onThemeModeSelected(themeMode: ThemeMode) {
        viewModelScope.launch {
            updateThemeModeUseCase(themeMode)
        }
    }
}
