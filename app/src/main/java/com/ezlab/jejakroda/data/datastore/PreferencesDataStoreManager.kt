package com.ezlab.jejakroda.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ezlab.jejakroda.domain.model.AppPreferences
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.jejakRodaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jejak_roda_prefs"
)

class PreferencesDataStoreManager(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ACTIVE_VEHICLE_ID = stringPreferencesKey("active_vehicle_id")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val WARNING_PERCENT = doublePreferencesKey("default_warning_percent")
        val REMINDER_BEFORE_KM = doublePreferencesKey("default_reminder_before_km")
        val REMINDER_BEFORE_DAYS = intPreferencesKey("default_reminder_before_days")
        val DUE_GRACE_KM = doublePreferencesKey("default_due_grace_km")
        val DUE_GRACE_DAYS = intPreferencesKey("default_due_grace_days")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")
        val LAST_BACKUP_FORMAT = stringPreferencesKey("last_backup_format")
    }

    val preferencesFlow: Flow<AppPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AppPreferences(
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                activeVehicleId = prefs[Keys.ACTIVE_VEHICLE_ID],
                distanceUnit = prefs[Keys.DISTANCE_UNIT]
                    ?.let { runCatching { DistanceUnit.valueOf(it) }.getOrNull() }
                    ?: DistanceUnit.KM,
                currencyCode = prefs[Keys.CURRENCY_CODE]
                    ?.let { runCatching { CurrencyCode.valueOf(it) }.getOrNull() }
                    ?: CurrencyCode.IDR,
                defaultWarningPercent = prefs[Keys.WARNING_PERCENT] ?: 0.85,
                defaultReminderBeforeKm = prefs[Keys.REMINDER_BEFORE_KM] ?: 500.0,
                defaultReminderBeforeDays = prefs[Keys.REMINDER_BEFORE_DAYS] ?: 14,
                defaultDueGraceKm = prefs[Keys.DUE_GRACE_KM] ?: 100.0,
                defaultDueGraceDays = prefs[Keys.DUE_GRACE_DAYS] ?: 0,
                lastBackupTimestamp = prefs[Keys.LAST_BACKUP_TIMESTAMP],
                lastBackupFormat = prefs[Keys.LAST_BACKUP_FORMAT]
            )
        }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setActiveVehicleId(vehicleId: String?) {
        dataStore.edit { prefs ->
            if (vehicleId == null) {
                prefs.remove(Keys.ACTIVE_VEHICLE_ID)
            } else {
                prefs[Keys.ACTIVE_VEHICLE_ID] = vehicleId
            }
        }
    }

    suspend fun setDistanceUnit(distanceUnit: DistanceUnit) {
        dataStore.edit { it[Keys.DISTANCE_UNIT] = distanceUnit.name }
    }

    suspend fun setCurrencyCode(currencyCode: CurrencyCode) {
        dataStore.edit { it[Keys.CURRENCY_CODE] = currencyCode.name }
    }

    suspend fun updateDefaultThresholds(
        warningPercent: Double,
        reminderBeforeKm: Double,
        reminderBeforeDays: Int,
        dueGraceKm: Double,
        dueGraceDays: Int
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.WARNING_PERCENT] = warningPercent
            prefs[Keys.REMINDER_BEFORE_KM] = reminderBeforeKm
            prefs[Keys.REMINDER_BEFORE_DAYS] = reminderBeforeDays
            prefs[Keys.DUE_GRACE_KM] = dueGraceKm
            prefs[Keys.DUE_GRACE_DAYS] = dueGraceDays
        }
    }

    suspend fun recordLastBackup(timestampMillis: Long, format: String) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_TIMESTAMP] = timestampMillis
            prefs[Keys.LAST_BACKUP_FORMAT] = format
        }
    }
}
