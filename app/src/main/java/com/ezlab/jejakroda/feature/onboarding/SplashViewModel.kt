package com.ezlab.jejakroda.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface SplashDestination {
    data object Loading : SplashDestination
    data object Onboarding : SplashDestination
    data object Dashboard : SplashDestination
}

class SplashViewModel(
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase
) : ViewModel() {

    val destination: StateFlow<SplashDestination> = observeAppPreferencesUseCase()
        .map { prefs ->
            if (prefs.onboardingCompleted) {
                SplashDestination.Dashboard
            } else {
                SplashDestination.Onboarding
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SplashDestination.Loading
        )
}
