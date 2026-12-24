package com.ezlab.jejakroda.feature.maintenance

import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.MaintenanceEvaluationResult
import com.ezlab.jejakroda.domain.model.MaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import com.ezlab.jejakroda.domain.model.TriggerSource
import kotlin.math.abs

fun MaintenanceTrackingMode.displayLabel(): String = when (this) {
    MaintenanceTrackingMode.KM_ONLY -> "Berdasarkan Kilometer"
    MaintenanceTrackingMode.TIME_ONLY -> "Berdasarkan Waktu"
    MaintenanceTrackingMode.KM_AND_TIME -> "Kilometer & Waktu"
    MaintenanceTrackingMode.CONDITION_BASED -> "Pemeriksaan Berkala"
}

fun TriggerSource.displayLabel(): String = when (this) {
    TriggerSource.NONE -> "Normal"
    TriggerSource.KM -> "Kilometer"
    TriggerSource.TIME -> "Waktu"
    TriggerSource.BOTH -> "Kilometer & Waktu"
    TriggerSource.CONDITION -> "Kondisi Pemeriksaan"
}

fun ConditionStatus.displayLabel(): String = when (this) {
    ConditionStatus.GOOD -> "Baik"
    ConditionStatus.NEEDS_CHECK -> "Perlu Diperiksa"
    ConditionStatus.NEEDS_REPAIR -> "Perlu Diperbaiki"
}

fun MaintenanceSchedule.intervalSummary(unit: DistanceUnit = DistanceUnit.KM): String {
    val parts = mutableListOf<String>()
    intervalKm?.let { parts += Formatters.formatDistance(it, unit) }
    intervalMonths?.let { parts += "$it bulan" }
    intervalDays?.let { parts += "$it hari" }
    return if (parts.isEmpty()) "Pemeriksaan berkala" else parts.joinToString(" / ")
}

fun MaintenanceEvaluationResult.remainingSummary(unit: DistanceUnit = DistanceUnit.KM): String {
    val parts = mutableListOf<String>()
    remainingKm?.let { km ->
        if (km < 0.0) {
            parts += "Lewat ${Formatters.formatDistance(abs(km), unit)}"
        } else if (km == 0.0) {
            parts += "Tepat target KM"
        } else {
            parts += "Sisa ${Formatters.formatDistance(km, unit)}"
        }
    }
    remainingDays?.let { days ->
        when {
            days < 0L -> parts += "Lewat ${abs(days)} hari"
            days == 0L -> parts += "Jatuh tempo hari ini"
            else -> parts += "Sisa $days hari"
        }
    }
    return if (parts.isEmpty()) "Pantau kondisi secara berkala" else parts.joinToString(" • ")
}
