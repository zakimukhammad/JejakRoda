package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.OdometerLog
import com.ezlab.jejakroda.domain.model.OdometerMetrics
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max

class OdometerMetricsCalculator {

    /**
     * Menghitung ulang rantai deltaKm & cumulativeDistanceKm secara kronologis ASC.
     * Menjaga cumulativeDistanceKm selalu monotonik naik bahkan saat speedometer direset/diganti.
     */
    fun recalculateChain(logsAsc: List<OdometerLog>): List<OdometerLog> {
        if (logsAsc.isEmpty()) return emptyList()

        val sorted = logsAsc.sortedWith(compareBy<OdometerLog> { it.recordedAt }.thenBy { it.createdAt })
        val result = ArrayList<OdometerLog>(sorted.size)

        var prevPanelKm = sorted.first().odometerKm
        var prevCumulativeKm = sorted.first().odometerKm

        sorted.forEachIndexed { index, log ->
            if (index == 0) {
                val base = max(0.0, log.odometerKm)
                prevPanelKm = base
                prevCumulativeKm = base
                result.add(
                    log.copy(
                        odometerKm = base,
                        deltaKm = 0.0,
                        cumulativeDistanceKm = base
                    )
                )
            } else if (log.entryType == OdometerEntryType.RESET_OR_REPLACEMENT) {
                val endOfOldPanel = log.previousPanelKm ?: prevPanelKm
                val preResetDelta = max(0.0, endOfOldPanel - prevPanelKm)
                val newCumulative = prevCumulativeKm + preResetDelta
                val newPanelStart = max(0.0, log.odometerKm)

                prevPanelKm = newPanelStart
                prevCumulativeKm = newCumulative
                result.add(
                    log.copy(
                        odometerKm = newPanelStart,
                        deltaKm = preResetDelta,
                        cumulativeDistanceKm = newCumulative
                    )
                )
            } else {
                val delta = max(0.0, log.odometerKm - prevPanelKm)
                val newCumulative = prevCumulativeKm + delta

                prevPanelKm = log.odometerKm
                prevCumulativeKm = newCumulative
                result.add(
                    log.copy(
                        deltaKm = delta,
                        cumulativeDistanceKm = newCumulative
                    )
                )
            }
        }
        return result
    }

    /**
     * Memvalidasi apakah nilai koreksi odometer pada entri tertentu konsisten dengan tetangga kronologis
     * di dalam segmen panel speedometer yang sama (tanpa melewati event RESET_OR_REPLACEMENT).
     */
    fun validateCorrectionBounds(
        logsAsc: List<OdometerLog>,
        targetId: String,
        newOdometerKm: Double
    ): String? {
        if (newOdometerKm < 0.0) return "Kilometer tidak boleh negatif."
        val sorted = logsAsc.sortedWith(compareBy<OdometerLog> { it.recordedAt }.thenBy { it.createdAt })
        val index = sorted.indexOfFirst { it.id == targetId }
        if (index == -1) return "Catatan odometer tidak ditemukan."

        val target = sorted[index]
        if (target.entryType == OdometerEntryType.RESET_OR_REPLACEMENT) {
            val next = sorted.getOrNull(index + 1)
            if (next != null && next.entryType != OdometerEntryType.RESET_OR_REPLACEMENT && newOdometerKm > next.odometerKm) {
                return "Nilai awal panel baru tidak boleh melebihi catatan berikutnya (${next.odometerKm.toLong()} km)."
            }
            return null
        }

        val prev = sorted.getOrNull(index - 1)
        if (prev != null && newOdometerKm < prev.odometerKm) {
            return "Nilai koreksi tidak boleh lebih kecil dari catatan sebelumnya (${prev.odometerKm.toLong()} km)."
        }

        val next = sorted.getOrNull(index + 1)
        if (next != null && next.entryType != OdometerEntryType.RESET_OR_REPLACEMENT && newOdometerKm > next.odometerKm) {
            return "Nilai koreksi tidak boleh lebih besar dari catatan berikutnya (${next.odometerKm.toLong()} km)."
        }

        return null
    }

    /**
     * Menghitung metrik jarak tempuh kendaraan termasuk rata-rata harian dan bulanan
     * menggunakan jendela 90 hari terakhir (minimal rentang 7 hari dan 2 entri).
     */
    fun calculateMetrics(
        logsAsc: List<OdometerLog>,
        latestServiceCumulativeKm: Double? = null,
        today: LocalDate
    ): OdometerMetrics {
        if (logsAsc.isEmpty()) return OdometerMetrics()

        val chain = recalculateChain(logsAsc)
        val latest = chain.last()
        val distanceSinceService = latestServiceCumulativeKm?.let {
            max(0.0, latest.cumulativeDistanceKm - it)
        }

        var avgDaily: Double? = null
        var avgMonthly: Double? = null

        if (chain.size >= 2) {
            val windowStart = today.minusDays(AVERAGE_WINDOW_DAYS)
            val recentLogs = chain.filter { !it.recordedDate.isBefore(windowStart) }
            val sample = if (recentLogs.size >= 2) recentLogs else chain
            val firstSample = sample.first()
            val lastSample = sample.last()
            val daysBetween = ChronoUnit.DAYS.between(firstSample.recordedDate, lastSample.recordedDate)

            if (daysBetween >= MIN_DAYS_FOR_AVERAGE) {
                val distance = max(0.0, lastSample.cumulativeDistanceKm - firstSample.cumulativeDistanceKm)
                val daily = distance / daysBetween.toDouble()
                avgDaily = daily
                avgMonthly = daily * AVG_DAYS_PER_MONTH
            }
        }

        return OdometerMetrics(
            currentOdometerKm = latest.odometerKm,
            currentCumulativeKm = latest.cumulativeDistanceKm,
            distanceSinceLastServiceKm = distanceSinceService,
            averageDailyKm = avgDaily,
            averageMonthlyKm = avgMonthly,
            totalEntries = chain.size
        )
    }

    companion object {
        private const val AVERAGE_WINDOW_DAYS = 90L
        private const val MIN_DAYS_FOR_AVERAGE = 7L
        private const val AVG_DAYS_PER_MONTH = 30.4375
    }
}
