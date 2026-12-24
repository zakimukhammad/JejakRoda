package com.ezlab.jejakroda.data.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class PreferencesDataStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun persistsThemeModeOnboardingAndUnitPreferences() = runTest {
        val testScope = TestScope(UnconfinedTestDispatcher(testScheduler) + Job())
        val dataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { tempFolder.newFile("test_prefs.preferences_pb") }
        )
        val manager = PreferencesDataStoreManager(dataStore)

        // Default values
        val initial = manager.preferencesFlow.first()
        assertEquals(ThemeMode.SYSTEM, initial.themeMode)
        assertFalse(initial.onboardingCompleted)
        assertEquals(DistanceUnit.KM, initial.distanceUnit)
        assertEquals(CurrencyCode.IDR, initial.currencyCode)
        assertEquals(0.85, initial.defaultWarningPercent, 0.001)

        // Update values
        manager.setThemeMode(ThemeMode.DARK)
        manager.setOnboardingCompleted(true)
        manager.setDistanceUnit(DistanceUnit.MI)
        manager.setCurrencyCode(CurrencyCode.MYR)
        manager.updateDefaultThresholds(
            warningPercent = 0.80,
            reminderBeforeKm = 400.0,
            reminderBeforeDays = 10,
            dueGraceKm = 50.0,
            dueGraceDays = 1
        )
        manager.recordLastBackup(timestampMillis = 1_700_000_000_000L, format = "ZIP")

        val updated = manager.preferencesFlow.first()
        assertEquals(ThemeMode.DARK, updated.themeMode)
        assertTrue(updated.onboardingCompleted)
        assertEquals(DistanceUnit.MI, updated.distanceUnit)
        assertEquals(CurrencyCode.MYR, updated.currencyCode)
        assertEquals(0.80, updated.defaultWarningPercent, 0.001)
        assertEquals(400.0, updated.defaultReminderBeforeKm, 0.001)
        assertEquals(10, updated.defaultReminderBeforeDays)
        assertEquals(50.0, updated.defaultDueGraceKm, 0.001)
        assertEquals(1, updated.defaultDueGraceDays)
        assertEquals(1_700_000_000_000L, updated.lastBackupTimestamp)
        assertEquals("ZIP", updated.lastBackupFormat)
    }
}
