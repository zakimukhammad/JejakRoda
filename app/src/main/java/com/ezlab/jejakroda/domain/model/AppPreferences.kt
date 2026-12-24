package com.ezlab.jejakroda.domain.model

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val onboardingCompleted: Boolean = false,
    val activeVehicleId: String? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val currencyCode: CurrencyCode = CurrencyCode.IDR,
    val defaultWarningPercent: Double = 0.85,
    val defaultReminderBeforeKm: Double = 500.0,
    val defaultReminderBeforeDays: Int = 14,
    val defaultDueGraceKm: Double = 100.0,
    val defaultDueGraceDays: Int = 0,
    val lastBackupTimestamp: Long? = null,
    val lastBackupFormat: String? = null
)
