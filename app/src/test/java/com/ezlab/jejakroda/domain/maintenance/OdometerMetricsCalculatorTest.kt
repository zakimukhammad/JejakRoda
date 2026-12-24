package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.OdometerLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class OdometerMetricsCalculatorTest {

    private val calculator = OdometerMetricsCalculator()

    @Test
    fun recalculateChainComputesMonotonicCumulativeDistanceAcrossReset() {
        val logs = listOf(
            log("1", 98000.0, OdometerEntryType.INITIAL, LocalDate.of(2026, 1, 1), 1000L),
            log("2", 99500.0, OdometerEntryType.REGULAR, LocalDate.of(2026, 2, 1), 2000L),
            // Reset dari 99.999 km -> 0 km
            log("3", 0.0, OdometerEntryType.RESET_OR_REPLACEMENT, LocalDate.of(2026, 2, 15), 3000L, previousPanelKm = 99999.0),
            // Melaju 500 km di panel baru
            log("4", 500.0, OdometerEntryType.REGULAR, LocalDate.of(2026, 3, 1), 4000L)
        )

        val chain = calculator.recalculateChain(logs)
        assertEquals(98000.0, chain[0].cumulativeDistanceKm, 0.001)
        assertEquals(1500.0, chain[1].deltaKm, 0.001)
        assertEquals(99500.0, chain[1].cumulativeDistanceKm, 0.001)
        assertEquals(499.0, chain[2].deltaKm, 0.001)
        assertEquals(99999.0, chain[2].cumulativeDistanceKm, 0.001)
        assertEquals(500.0, chain[3].deltaKm, 0.001)
        assertEquals(100499.0, chain[3].cumulativeDistanceKm, 0.001)
        assertEquals(500.0, chain[3].odometerKm, 0.001)
    }

    @Test
    fun validateCorrectionBoundsRejectsOutOfOrderAndAcceptsValidMiddleCorrection() {
        val logs = listOf(
            log("1", 10000.0, OdometerEntryType.INITIAL, LocalDate.of(2026, 1, 1), 1000L),
            log("2", 15000.0, OdometerEntryType.REGULAR, LocalDate.of(2026, 2, 1), 2000L),
            log("3", 20000.0, OdometerEntryType.REGULAR, LocalDate.of(2026, 3, 1), 3000L)
        )

        assertNull(calculator.validateCorrectionBounds(logs, "2", 14500.0))
        assertNotNull(calculator.validateCorrectionBounds(logs, "2", 9500.0))
        assertNotNull(calculator.validateCorrectionBounds(logs, "2", 21000.0))
        assertNotNull(calculator.validateCorrectionBounds(logs, "2", -100.0))
    }

    @Test
    fun calculateMetricsComputesDailyAndMonthlyAverageWhenSpanAtLeastSevenDays() {
        val logs = listOf(
            log("1", 10000.0, OdometerEntryType.INITIAL, LocalDate.of(2026, 11, 1), 1000L),
            log("2", 11500.0, OdometerEntryType.REGULAR, LocalDate.of(2026, 12, 1), 2000L)
        )

        val metrics = calculator.calculateMetrics(
            logsAsc = logs,
            latestServiceCumulativeKm = 11000.0,
            today = LocalDate.of(2026, 12, 10)
        )

        assertEquals(11500.0, metrics.currentOdometerKm, 0.001)
        assertEquals(500.0, metrics.distanceSinceLastServiceKm!!, 0.001)
        // 1500 km / 30 hari = 50 km/hari
        assertEquals(50.0, metrics.averageDailyKm!!, 0.01)
        assertEquals(50.0 * 30.4375, metrics.averageMonthlyKm!!, 0.1)
    }

    private fun log(
        id: String,
        km: Double,
        type: OdometerEntryType,
        date: LocalDate,
        recordedAt: Long,
        previousPanelKm: Double? = null
    ) = OdometerLog(
        id = id,
        vehicleId = "v1",
        odometerKm = km,
        cumulativeDistanceKm = km,
        deltaKm = 0.0,
        entryType = type,
        previousPanelKm = previousPanelKm,
        recordedDate = date,
        recordedAt = recordedAt,
        createdAt = recordedAt,
        updatedAt = recordedAt
    )
}
