package com.ezlab.jejakroda.data.repository

import com.ezlab.jejakroda.data.datastore.PreferencesDataStoreManager
import com.ezlab.jejakroda.domain.model.AppPreferences
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ThemeMode
import com.ezlab.jejakroda.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow

class PreferencesRepositoryImpl(
    private val dataStoreManager: PreferencesDataStoreManager
) : PreferencesRepository {

    override fun observePreferences(): Flow<AppPreferences> = dataStoreManager.preferencesFlow

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStoreManager.setThemeMode(themeMode)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStoreManager.setOnboardingCompleted(completed)
    }

    override suspend fun setActiveVehicleId(vehicleId: String?) {
        dataStoreManager.setActiveVehicleId(vehicleId)
    }

    override suspend fun setDistanceUnit(distanceUnit: DistanceUnit) {
        dataStoreManager.setDistanceUnit(distanceUnit)
    }

    override suspend fun setCurrencyCode(currencyCode: CurrencyCode) {
        dataStoreManager.setCurrencyCode(currencyCode)
    }

    override suspend fun updateDefaultThresholds(
        warningPercent: Double,
        reminderBeforeKm: Double,
        reminderBeforeDays: Int,
        dueGraceKm: Double,
        dueGraceDays: Int
    ) {
        dataStoreManager.updateDefaultThresholds(
            warningPercent = warningPercent,
            reminderBeforeKm = reminderBeforeKm,
            reminderBeforeDays = reminderBeforeDays,
            dueGraceKm = dueGraceKm,
            dueGraceDays = dueGraceDays
        )
    }

    override suspend fun recordLastBackup(timestampMillis: Long, format: String) {
        dataStoreManager.recordLastBackup(timestampMillis, format)
    }
}
