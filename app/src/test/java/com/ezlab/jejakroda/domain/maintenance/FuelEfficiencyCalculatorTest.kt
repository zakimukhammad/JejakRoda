package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.FuelLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class FuelEfficiencyCalculatorTest {

    private val calculator = FuelEfficiencyCalculator()

    private fun log(
        id: String,
        day: Int,
        km: Double,
        liters: Double,
        pricePerLiter: Double = 13_000.0,
        full: Boolean = true,
        missed: Boolean = false
    ) = FuelLog(
        id = id,
        vehicleId = "v1",
        refuelDate = LocalDate.of(2026, 12, day),
        recordedAt = day * 86_400_000L,
        odometerKm = km,
        cumulativeDistanceKm = km,
        volumeLiters = liters,
        pricePerLiter = pricePerLiter,
        totalCost = liters * pricePerLiter,
        fuelType = "Pertamax",
        isFullTank = full,
        isMissedPrevious = missed
    )

    @Test
    fun fullToFullNormalCalculatesExactKmPerLiterAndCostPerKm() {
        val logs = listOf(
            log("f1", day = 1, km = 10_000.0, liters = 30.0, full = true),
            log("f2", day = 8, km = 10_400.0, liters = 25.0, pricePerLiter = 12_000.0, full = true)
        )
        val res = calculator.recalculateChain(logs)
        assertNull(res.updatedLogsAsc[0].calculatedKmPerLiter)
        // 400 km / 25 L = 16.0 km/L; cost = 300,000 / 400 = 750 Rp/km
        assertEquals(16.0, res.updatedLogsAsc[1].calculatedKmPerLiter!!, 0.001)
        assertEquals(750.0, res.updatedLogsAsc[1].calculatedCostPerKm!!, 0.001)
        assertEquals(16.0, res.summary.averageKmPerLiter!!, 0.001)
    }

    @Test
    fun twoPartialFillsFollowedByFullAccumulatesLitersAndCost() {
        val logs = listOf(
            log("f1", day = 1, km = 10_000.0, liters = 35.0, full = true),
            log("f2", day = 5, km = 10_150.0, liters = 10.0, full = false),
            log("f3", day = 10, km = 10_320.0, liters = 10.0, full = false),
            log("f4", day = 15, km = 10_600.0, liters = 20.0, full = true)
        )
        val res = calculator.recalculateChain(logs)
        assertNull(res.updatedLogsAsc[0].calculatedKmPerLiter)
        assertNull(res.updatedLogsAsc[1].calculatedKmPerLiter)
        assertNull(res.updatedLogsAsc[2].calculatedKmPerLiter)
        // Total distance = 600 km; total liters across f2+f3+f4 = 10 + 10 + 20 = 40 L => 15.0 km/L
        assertEquals(15.0, res.updatedLogsAsc[3].calculatedKmPerLiter!!, 0.001)
        assertEquals(15.0, res.summary.averageKmPerLiter!!, 0.001)
    }

    @Test
    fun missedPreviousBreaksSegmentAndResetsAnchor() {
        val logs = listOf(
            log("f1", day = 1, km = 10_000.0, liters = 30.0, full = true),
            log("f2", day = 10, km = 11_200.0, liters = 20.0, full = true, missed = true),
            log("f3", day = 15, km = 11_500.0, liters = 25.0, full = true)
        )
        val res = calculator.recalculateChain(logs)
        assertNull(res.updatedLogsAsc[0].calculatedKmPerLiter)
        assertNull(res.updatedLogsAsc[1].calculatedKmPerLiter) // segmen terputus, bukan 1200/20 = 60 km/L!
        // f3 dihitung dari jangkar baru f2: 300 km / 25 L = 12.0 km/L
        assertEquals(12.0, res.updatedLogsAsc[2].calculatedKmPerLiter!!, 0.001)
        assertEquals(12.0, res.summary.averageKmPerLiter!!, 0.001)
    }

    @Test
    fun averageKmPerLiterIsDistanceWeightedNotSimpleArithmeticMean() {
        val logs = listOf(
            log("f1", day = 1, km = 10_000.0, liters = 30.0, full = true),
            // Segmen 1: 100 km / 10 L = 10.0 km/L
            log("f2", day = 5, km = 10_100.0, liters = 10.0, full = true),
            // Segmen 2: 900 km / 45 L = 20.0 km/L
            log("f3", day = 15, km = 11_000.0, liters = 45.0, full = true)
        )
        val res = calculator.recalculateChain(logs)
        // Simple arithmetic mean would be (10 + 20)/2 = 15.0 km/L.
        // True distance-weighted avg = (100 + 900) / (10 + 45) = 1000 / 55 = 18.1818 km/L!
        assertEquals(1000.0 / 55.0, res.summary.averageKmPerLiter!!, 0.001)
    }
}
