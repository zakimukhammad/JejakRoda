package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.AppPreferences
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.MaintenanceCalculationInput
import com.ezlab.jejakroda.domain.model.MaintenanceEvaluationResult
import com.ezlab.jejakroda.domain.model.MaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import com.ezlab.jejakroda.domain.model.ReminderThresholdConfig
import com.ezlab.jejakroda.domain.model.TriggerSource
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleType
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class MaintenanceCalculationEngine {

    fun buildThresholdConfig(
        vehicleType: VehicleType,
        schedule: MaintenanceSchedule,
        preferences: AppPreferences
    ): ReminderThresholdConfig {
        val defaultBeforeKm = if (vehicleType == VehicleType.BICYCLE) {
            minOf(preferences.defaultReminderBeforeKm, BICYCLE_DEFAULT_REMINDER_BEFORE_KM)
        } else {
            preferences.defaultReminderBeforeKm
        }
        val defaultGraceKm = if (vehicleType == VehicleType.BICYCLE) {
            minOf(preferences.defaultDueGraceKm, BICYCLE_DEFAULT_DUE_GRACE_KM)
        } else {
            preferences.defaultDueGraceKm
        }

        return ReminderThresholdConfig(
            warningPercent = schedule.warningThresholdPercent ?: preferences.defaultWarningPercent,
            reminderBeforeKm = schedule.reminderBeforeKm ?: defaultBeforeKm,
            reminderBeforeDays = schedule.reminderBeforeDays ?: preferences.defaultReminderBeforeDays,
            dueGraceKm = defaultGraceKm,
            dueGraceDays = preferences.defaultDueGraceDays
        )
    }

    fun evaluateSchedule(
        vehicle: Vehicle,
        schedule: MaintenanceSchedule,
        today: LocalDate,
        preferences: AppPreferences
    ): MaintenanceEvaluationResult {
        val thresholds = buildThresholdConfig(vehicle.vehicleType, schedule, preferences)
        return evaluate(
            MaintenanceCalculationInput(
                vehicleType = vehicle.vehicleType,
                currentOdometerKm = vehicle.currentOdometerKm,
                currentCumulativeKm = vehicle.currentCumulativeKm,
                trackingMode = schedule.trackingMode,
                lastDoneOdometerKm = schedule.lastDoneOdometerKm,
                lastDoneCumulativeKm = schedule.lastDoneCumulativeKm,
                lastDoneDate = schedule.lastDoneDate,
                lastConditionStatus = schedule.lastConditionStatus,
                intervalKm = schedule.intervalKm,
                intervalMonths = schedule.intervalMonths,
                intervalDays = schedule.intervalDays,
                today = today,
                thresholds = thresholds
            )
        )
    }

    fun evaluate(input: MaintenanceCalculationInput): MaintenanceEvaluationResult {
        val useKm = input.trackingMode == MaintenanceTrackingMode.KM_ONLY ||
            input.trackingMode == MaintenanceTrackingMode.KM_AND_TIME
        val useTime = input.trackingMode == MaintenanceTrackingMode.TIME_ONLY ||
            input.trackingMode == MaintenanceTrackingMode.KM_AND_TIME ||
            (input.trackingMode == MaintenanceTrackingMode.CONDITION_BASED &&
                ((input.intervalMonths ?: 0) > 0 || (input.intervalDays ?: 0) > 0))

        // 1. Evaluasi Dimensi Kilometer
        var hasAnomaly = false
        var distanceSinceLast: Double? = null
        var remainingKm: Double? = null
        var targetCumulativeKm: Double? = null
        var targetOdometerKm: Double? = null
        var kmProgress: Double? = null
        var kmStatus: MaintenanceStatus? = null

        if (useKm && input.intervalKm != null && input.intervalKm > 0.0 && input.lastDoneCumulativeKm != null) {
            val rawDiff = input.currentCumulativeKm - input.lastDoneCumulativeKm
            if (rawDiff < 0.0) {
                hasAnomaly = true
                distanceSinceLast = 0.0
            } else {
                distanceSinceLast = rawDiff
            }
            remainingKm = input.intervalKm - distanceSinceLast
            targetCumulativeKm = input.lastDoneCumulativeKm + input.intervalKm
            targetOdometerKm = (input.currentOdometerKm + remainingKm).coerceAtLeast(0.0)
            kmProgress = distanceSinceLast / input.intervalKm
            kmStatus = classifyDistanceStatus(
                remainingKm = remainingKm,
                progress = kmProgress,
                thresholds = input.thresholds
            )
        }

        // 2. Evaluasi Dimensi Waktu (java.time.LocalDate — kebal perubahan zona waktu)
        var targetDate: LocalDate? = null
        var elapsedDays: Long? = null
        var remainingDays: Long? = null
        var timeProgress: Double? = null
        var timeStatus: MaintenanceStatus? = null

        val hasTimeInterval = (input.intervalMonths ?: 0) > 0 || (input.intervalDays ?: 0) > 0
        if (useTime && input.lastDoneDate != null && hasTimeInterval) {
            var calculatedTarget = input.lastDoneDate
            if ((input.intervalMonths ?: 0) > 0) {
                calculatedTarget = calculatedTarget.plusMonths(input.intervalMonths!!.toLong())
            }
            if ((input.intervalDays ?: 0) > 0) {
                calculatedTarget = calculatedTarget.plusDays(input.intervalDays!!.toLong())
            }
            targetDate = calculatedTarget
            val totalDays = ChronoUnit.DAYS.between(input.lastDoneDate, calculatedTarget).coerceAtLeast(1L)
            elapsedDays = ChronoUnit.DAYS.between(input.lastDoneDate, input.today).coerceAtLeast(0L)
            remainingDays = ChronoUnit.DAYS.between(input.today, calculatedTarget)
            timeProgress = elapsedDays.toDouble() / totalDays.toDouble()
            timeStatus = classifyTimeStatus(
                remainingDays = remainingDays,
                progress = timeProgress,
                thresholds = input.thresholds
            )
        }

        // 3. Evaluasi Kondisi Manual (CONDITION_BASED)
        val conditionStatus: MaintenanceStatus? = if (input.trackingMode == MaintenanceTrackingMode.CONDITION_BASED) {
            when (input.lastConditionStatus) {
                ConditionStatus.NEEDS_REPAIR -> MaintenanceStatus.OVERDUE
                ConditionStatus.NEEDS_CHECK -> MaintenanceStatus.APPROACHING
                ConditionStatus.GOOD, null -> MaintenanceStatus.NORMAL
            }
        } else null

        // 4. Gabungkan — Prinsip "Mana yang Tercapai Lebih Dahulu"
        val (finalStatus, trigger) = resolveCombinedStatus(kmStatus, timeStatus, conditionStatus)
        val rawProgress = listOfNotNull(
            kmProgress,
            timeProgress,
            when (conditionStatus) {
                MaintenanceStatus.OVERDUE -> 1.0
                MaintenanceStatus.APPROACHING -> input.thresholds.warningPercent
                else -> null
            }
        ).maxOrNull() ?: 0.0

        return MaintenanceEvaluationResult(
            status = finalStatus,
            triggerSource = trigger,
            overallProgress = rawProgress.toFloat().coerceIn(0f, 1f),
            rawOverallProgress = rawProgress,
            targetOdometerKm = targetOdometerKm,
            targetCumulativeKm = targetCumulativeKm,
            distanceSinceLastKm = distanceSinceLast,
            remainingKm = remainingKm,
            kmProgress = kmProgress,
            kmStatus = kmStatus,
            targetDate = targetDate,
            elapsedDays = elapsedDays,
            remainingDays = remainingDays,
            timeProgress = timeProgress,
            timeStatus = timeStatus,
            hasOdometerAnomaly = hasAnomaly
        )
    }

    private fun classifyDistanceStatus(
        remainingKm: Double,
        progress: Double,
        thresholds: ReminderThresholdConfig
    ): MaintenanceStatus = when {
        remainingKm < -thresholds.dueGraceKm -> MaintenanceStatus.OVERDUE
        remainingKm <= 0.0 -> MaintenanceStatus.DUE
        progress >= thresholds.warningPercent || remainingKm <= thresholds.reminderBeforeKm ->
            MaintenanceStatus.APPROACHING
        else -> MaintenanceStatus.NORMAL
    }

    private fun classifyTimeStatus(
        remainingDays: Long,
        progress: Double,
        thresholds: ReminderThresholdConfig
    ): MaintenanceStatus = when {
        remainingDays < -thresholds.dueGraceDays -> MaintenanceStatus.OVERDUE
        remainingDays <= 0L -> MaintenanceStatus.DUE
        progress >= thresholds.warningPercent || remainingDays <= thresholds.reminderBeforeDays ->
            MaintenanceStatus.APPROACHING
        else -> MaintenanceStatus.NORMAL
    }

    private fun resolveCombinedStatus(
        kmStatus: MaintenanceStatus?,
        timeStatus: MaintenanceStatus?,
        conditionStatus: MaintenanceStatus?
    ): Pair<MaintenanceStatus, TriggerSource> {
        val candidates = listOfNotNull(
            kmStatus?.let { it to TriggerSource.KM },
            timeStatus?.let { it to TriggerSource.TIME },
            conditionStatus?.let { it to TriggerSource.CONDITION }
        )
        if (candidates.isEmpty()) return MaintenanceStatus.NORMAL to TriggerSource.NONE

        val maxRank = candidates.maxOf { it.first.severityRank }
        val winners = candidates.filter { it.first.severityRank == maxRank }
        val finalStatus = winners.first().first

        val trigger = when {
            finalStatus == MaintenanceStatus.NORMAL -> TriggerSource.NONE
            winners.any { it.second == TriggerSource.KM } && winners.any { it.second == TriggerSource.TIME } ->
                TriggerSource.BOTH
            else -> winners.first().second
        }
        return finalStatus to trigger
    }

    companion object {
        private const val BICYCLE_DEFAULT_REMINDER_BEFORE_KM = 50.0
        private const val BICYCLE_DEFAULT_DUE_GRACE_KM = 10.0
    }
}
