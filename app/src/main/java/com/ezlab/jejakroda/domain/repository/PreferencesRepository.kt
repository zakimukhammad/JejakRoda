package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.domain.model.AppPreferences
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    fun observePreferences(): Flow<AppPreferences>
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setActiveVehicleId(vehicleId: String?)
    suspend fun setDistanceUnit(distanceUnit: DistanceUnit)
    suspend fun setCurrencyCode(currencyCode: CurrencyCode)
    suspend fun updateDefaultThresholds(
        warningPercent: Double,
        reminderBeforeKm: Double,
        reminderBeforeDays: Int,
        dueGraceKm: Double,
        dueGraceDays: Int
    )
    suspend fun recordLastBackup(timestampMillis: Long, format: String)
}
