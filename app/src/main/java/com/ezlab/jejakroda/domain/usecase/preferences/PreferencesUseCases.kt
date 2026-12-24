package com.ezlab.jejakroda.domain.usecase.preferences

import com.ezlab.jejakroda.domain.model.AppPreferences
import com.ezlab.jejakroda.domain.model.ThemeMode
import com.ezlab.jejakroda.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow

class ObserveAppPreferencesUseCase(
    private val preferencesRepository: PreferencesRepository
) {
    operator fun invoke(): Flow<AppPreferences> = preferencesRepository.observePreferences()
}

class CompleteOnboardingUseCase(
    private val preferencesRepository: PreferencesRepository
) {
    suspend operator fun invoke() {
        preferencesRepository.setOnboardingCompleted(true)
    }
}

class UpdateThemeModeUseCase(
    private val preferencesRepository: PreferencesRepository
) {
    suspend operator fun invoke(themeMode: ThemeMode) {
        preferencesRepository.setThemeMode(themeMode)
    }
}
