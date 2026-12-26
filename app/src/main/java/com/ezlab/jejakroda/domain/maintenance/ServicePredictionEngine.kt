package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.EvaluatedMaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import com.ezlab.jejakroda.domain.model.OdometerLog
import com.ezlab.jejakroda.domain.model.ServicePrediction
import com.ezlab.jejakroda.domain.model.TriggerSource
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

class ServicePredictionEngine(
    private val odometerMetricsCalculator: OdometerMetricsCalculator
) {
    /**
     * Memprediksi estimasi tanggal jadwal servis berikutnya berdasarkan rata-rata jarak harian
     * 90 hari terakhir (butuh >= 2 catatan odometer dalam rentang >= 7 hari) dan/atau target tanggal.
     */
    fun predict(
        evaluated: EvaluatedMaintenanceSchedule,
        odometerLogsAsc: List<OdometerLog>,
        today: LocalDate
    ): ServicePrediction {
        val schedule = evaluated.schedule
        val eval = evaluated.evaluation

        if (schedule.trackingMode == MaintenanceTrackingMode.CONDITION_BASED) {
            return ServicePrediction(
                hasSufficientData = false,
                infoMessage = "Komponen ini dipantau berdasarkan kondisi fisik, tidak menggunakan prediksi kilometer."
            )
        }

        if (eval.status == MaintenanceStatus.DUE || eval.status == MaintenanceStatus.OVERDUE) {
            return ServicePrediction(
                predictedDate = today,
                predictedSource = eval.triggerSource,
                estimatedDaysUntilDue = 0L,
                hasSufficientData = true,
                infoMessage = "Komponen sudah mencapai atau melewati jadwal perawatan. Segera jadwalkan penggantian."
            )
        }

        val metrics = odometerMetricsCalculator.calculateMetrics(
            logsAsc = odometerLogsAsc,
            latestServiceCumulativeKm = null,
            today = today
        )
        val avgDailyKm = metrics.averageDailyKm

        if (schedule.trackingMode == MaintenanceTrackingMode.TIME_ONLY) {
            val targetDate = eval.targetDate
            return if (targetDate != null) {
                val days = ChronoUnit.DAYS.between(today, targetDate).coerceAtLeast(0L)
                ServicePrediction(
                    predictedDate = targetDate,
                    predictedSource = TriggerSource.TIME,
                    estimatedDaysUntilDue = days,
                    averageDailyKm = avgDailyKm,
                    hasSufficientData = true
                )
            } else {
                ServicePrediction(
                    hasSufficientData = false,
                    infoMessage = "Jadwal waktu belum ditentukan."
                )
            }
        }

        // KM_ONLY atau KM_AND_TIME
        val remainingKm = eval.remainingKm
        val targetDate = eval.targetDate

        val predictedKmDate: LocalDate? = if (avgDailyKm != null && avgDailyKm >= MIN_DAILY_KM_FOR_PREDICTION && remainingKm != null && remainingKm > 0.0) {
            val daysNeeded = ceil(remainingKm / avgDailyKm).toLong().coerceAtLeast(1L)
            today.plusDays(daysNeeded)
        } else {
            null
        }

        // Kasus 1: Kedua prediksi tersedia (KM_AND_TIME) -> ambil yang lebih cepat tercapai!
        if (predictedKmDate != null && targetDate != null) {
            val (chosenDate, source) = when {
                predictedKmDate.isBefore(targetDate) -> predictedKmDate to TriggerSource.KM
                targetDate.isBefore(predictedKmDate) -> targetDate to TriggerSource.TIME
                else -> predictedKmDate to TriggerSource.BOTH
            }
            val days = ChronoUnit.DAYS.between(today, chosenDate).coerceAtLeast(0L)
            return ServicePrediction(
                predictedDate = chosenDate,
                predictedSource = source,
                estimatedDaysUntilDue = days,
                averageDailyKm = avgDailyKm,
                hasSufficientData = true
            )
        }

        // Kasus 2: Hanya prediksi KM tersedia
        if (predictedKmDate != null) {
            val days = ChronoUnit.DAYS.between(today, predictedKmDate).coerceAtLeast(0L)
            return ServicePrediction(
                predictedDate = predictedKmDate,
                predictedSource = TriggerSource.KM,
                estimatedDaysUntilDue = days,
                averageDailyKm = avgDailyKm,
                hasSufficientData = true
            )
        }

        // Kasus 3: Prediksi KM tidak tersedia (data kurang atau jarang dipakai), tetapi targetDate ada
        if (targetDate != null) {
            val days = ChronoUnit.DAYS.between(today, targetDate).coerceAtLeast(0L)
            val note = if (avgDailyKm != null && avgDailyKm < MIN_DAILY_KM_FOR_PREDICTION) {
                "Kendaraan jarang digunakan (< 0,5 km/hari). Prediksi mengacu pada jadwal waktu."
            } else {
                "Data odometer belum cukup (min. 2 catatan dalam ≥ 7 hari) untuk prediksi KM. Estimasi mengacu pada jadwal waktu."
            }
            return ServicePrediction(
                predictedDate = targetDate,
                predictedSource = TriggerSource.TIME,
                estimatedDaysUntilDue = days,
                averageDailyKm = avgDailyKm,
                hasSufficientData = true,
                infoMessage = note
            )
        }

        // Kasus 4: KM_ONLY tetapi belum cukup data atau kendaraan jarang dipakai
        val insufficientMsg = if (avgDailyKm != null && avgDailyKm < MIN_DAILY_KM_FOR_PREDICTION) {
            "Kendaraan sangat jarang digunakan (rata-rata < 0,5 km/hari), sehingga prediksi tanggal berbasis kilometer belum dapat dihitung."
        } else {
            "Belum cukup data odometer untuk memprediksi tanggal servis (butuh minimal 2 pencatatan kilometer dalam rentang ≥ 7 hari)."
        }
        return ServicePrediction(
            averageDailyKm = avgDailyKm,
            hasSufficientData = false,
            infoMessage = insufficientMsg
        )
    }

    companion object {
        const val MIN_DAILY_KM_FOR_PREDICTION = 0.5
    }
}
