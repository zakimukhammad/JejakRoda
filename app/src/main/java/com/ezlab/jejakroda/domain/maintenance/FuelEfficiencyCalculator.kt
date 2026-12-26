package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.FuelLog
import com.ezlab.jejakroda.domain.model.FuelSummary

class FuelEfficiencyCalculator {

    data class ChainCalculationResult(
        val updatedLogsAsc: List<FuelLog>,
        val summary: FuelSummary
    )

    /**
     * Metode perhitungan *Full-to-Full Cumulative* (BL-FUE):
     * - Pengisian pertama: `calculatedKmPerLiter = null` (menjadi jangkar jika `isFullTank`).
     * - `isMissedPrevious == true`: memutus segmen perhitungan, mereset akumulator parsial, dan
     *   menjadi jangkar baru hanya jika `isFullTank == true`.
     * - `isFullTank == false`: tidak dihitung instan (`null`), volume & biaya diakumulasi ke
     *   pengisian penuh berikutnya.
     * - `isFullTank == true`: menghitung `distance / totalSegmentLiters` dan `totalSegmentCost / distance`
     *   bila ada jangkar penuh sebelumnya dan `distance > 0`.
     * - Rata-rata keseluruhan (`averageKmPerLiter`) dihitung secara *distance-weighted*:
     *   `totalValidDistance / totalValidLiters`.
     */
    fun recalculateChain(logsAsc: List<FuelLog>): ChainCalculationResult {
        if (logsAsc.isEmpty()) {
            return ChainCalculationResult(emptyList(), FuelSummary())
        }

        val sorted = logsAsc.sortedWith(compareBy<FuelLog> { it.recordedAt }.thenBy { it.createdAt })
        val result = ArrayList<FuelLog>(sorted.size)

        var lastFullAnchor: FuelLog? = null
        var pendingLiters = 0.0
        var pendingCost = 0.0

        var totalValidDistance = 0.0
        var totalValidLiters = 0.0
        var totalValidCost = 0.0
        var latestKmPerLiter: Double? = null

        for ((index, log) in sorted.withIndex()) {
            if (index == 0) {
                val cleared = log.copy(calculatedKmPerLiter = null, calculatedCostPerKm = null)
                result.add(cleared)
                if (cleared.isFullTank) {
                    lastFullAnchor = cleared
                }
                pendingLiters = 0.0
                pendingCost = 0.0
                continue
            }

            if (log.isMissedPrevious) {
                val cleared = log.copy(calculatedKmPerLiter = null, calculatedCostPerKm = null)
                result.add(cleared)
                pendingLiters = 0.0
                pendingCost = 0.0
                lastFullAnchor = if (cleared.isFullTank) cleared else null
                continue
            }

            if (!log.isFullTank) {
                val cleared = log.copy(calculatedKmPerLiter = null, calculatedCostPerKm = null)
                result.add(cleared)
                if (lastFullAnchor != null) {
                    pendingLiters += log.volumeLiters
                    pendingCost += log.totalCost
                }
                continue
            }

            // isFullTank == true && !isMissedPrevious
            val anchor = lastFullAnchor
            if (anchor == null) {
                val cleared = log.copy(calculatedKmPerLiter = null, calculatedCostPerKm = null)
                result.add(cleared)
                lastFullAnchor = cleared
                pendingLiters = 0.0
                pendingCost = 0.0
                continue
            }

            val distanceKm = log.cumulativeDistanceKm - anchor.cumulativeDistanceKm
            val segmentLiters = pendingLiters + log.volumeLiters
            val segmentCost = pendingCost + log.totalCost

            val (kmPerLiter, costPerKm) = if (distanceKm > 0.0 && segmentLiters > 0.0) {
                val eff = distanceKm / segmentLiters
                val cpk = segmentCost / distanceKm
                totalValidDistance += distanceKm
                totalValidLiters += segmentLiters
                totalValidCost += segmentCost
                latestKmPerLiter = eff
                eff to cpk
            } else {
                null to null
            }

            val updated = log.copy(
                calculatedKmPerLiter = kmPerLiter,
                calculatedCostPerKm = costPerKm
            )
            result.add(updated)
            lastFullAnchor = updated
            pendingLiters = 0.0
            pendingCost = 0.0
        }

        val summary = FuelSummary(
            totalLiters = result.sumOf { it.volumeLiters },
            totalCost = result.sumOf { it.totalCost },
            totalValidDistanceKm = totalValidDistance,
            averageKmPerLiter = if (totalValidDistance > 0.0 && totalValidLiters > 0.0) {
                totalValidDistance / totalValidLiters
            } else {
                null
            },
            averageCostPerKm = if (totalValidDistance > 0.0) {
                totalValidCost / totalValidDistance
            } else {
                null
            },
            latestKmPerLiter = latestKmPerLiter,
            totalEntries = result.size
        )

        return ChainCalculationResult(
            updatedLogsAsc = result,
            summary = summary
        )
    }
}
