package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.MaintenanceCalculationInput
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import com.ezlab.jejakroda.domain.model.ReminderThresholdConfig
import com.ezlab.jejakroda.domain.model.TriggerSource
import com.ezlab.jejakroda.domain.model.VehicleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MaintenanceCalculationEngineTest {

    private val engine = MaintenanceCalculationEngine()
    private val defaultThresholds = ReminderThresholdConfig(
        warningPercent = 0.85,
        reminderBeforeKm = 500.0,
        reminderBeforeDays = 14,
        dueGraceKm = 100.0,
        dueGraceDays = 0
    )

    // TC-01: Oli diganti pada 20.000 km, 1 Jan, interval 5.000 km / 6 bulan -> Normal 0%
    @Test
    fun tc01_justReplacedOilReturnsNormalZeroProgressAndExactTargets() {
        val res = engine.evaluate(oilInput(currentKm = 20000.0, today = LocalDate.of(2026, 1, 1)))
        assertEquals(MaintenanceStatus.NORMAL, res.status)
        assertEquals(TriggerSource.NONE, res.triggerSource)
        assertEquals(25000.0, res.targetOdometerKm!!, 0.001)
        assertEquals(LocalDate.of(2026, 7, 1), res.targetDate)
        assertEquals(0.0f, res.overallProgress, 0.001f)
    }

    // TC-02: Odometer mencapai tepat 25.000 km sebelum tanggal jatuh tempo -> DUE (trigger KM)
    @Test
    fun tc02_reachingTargetKmBeforeDateReturnsDueTriggeredByKm() {
        val res = engine.evaluate(oilInput(currentKm = 25000.0, today = LocalDate.of(2026, 4, 15)))
        assertEquals(MaintenanceStatus.DUE, res.status)
        assertEquals(TriggerSource.KM, res.triggerSource)
        assertEquals(0.0, res.remainingKm!!, 0.001)
    }

    // TC-03: Tanggal mencapai 6 bulan sebelum KM tercapai -> DUE pada 1 Jul, OVERDUE pada 5 Jul
    @Test
    fun tc03_reachingTargetDateBeforeKmReturnsDueThenOverdueTriggeredByTime() {
        val dueRes = engine.evaluate(oilInput(currentKm = 21500.0, today = LocalDate.of(2026, 7, 1)))
        assertEquals(MaintenanceStatus.DUE, dueRes.status)
        assertEquals(TriggerSource.TIME, dueRes.triggerSource)
        assertEquals(0L, dueRes.remainingDays)

        val overdueRes = engine.evaluate(oilInput(currentKm = 21500.0, today = LocalDate.of(2026, 7, 5)))
        assertEquals(MaintenanceStatus.OVERDUE, overdueRes.status)
        assertEquals(TriggerSource.TIME, overdueRes.triggerSource)
        assertEquals(-4L, overdueRes.remainingDays)
    }

    // TC-04: Kilometer melewati batas grace sebelum tanggal interval -> OVERDUE (trigger KM)
    @Test
    fun tc04_exceedingTargetKmGraceBeforeDateReturnsOverdueTriggeredByKm() {
        val res = engine.evaluate(oilInput(currentKm = 25300.0, today = LocalDate.of(2026, 3, 20)))
        assertEquals(MaintenanceStatus.OVERDUE, res.status)
        assertEquals(TriggerSource.KM, res.triggerSource)
        assertEquals(-300.0, res.remainingKm!!, 0.001)
    }

    // TC-05: Komponen diganti lebih awal (23.000 km pada 15 Mei) -> target baru dari aktual (28.000 km / 15 Nov)
    @Test
    fun tc05_earlyReplacementCalculatesNextTargetFromActualPoint() {
        val res = engine.evaluate(
            oilInput(
                currentKm = 23000.0,
                lastDoneKm = 23000.0,
                lastDoneDate = LocalDate.of(2026, 5, 15),
                today = LocalDate.of(2026, 5, 15)
            )
        )
        assertEquals(MaintenanceStatus.NORMAL, res.status)
        assertEquals(28000.0, res.targetOdometerKm!!, 0.001)
        assertEquals(LocalDate.of(2026, 11, 15), res.targetDate)
    }

    // TC-06: Komponen diganti terlambat (26.800 km pada 1 Agu) -> target baru 31.800 km / 1 Feb 2027
    @Test
    fun tc06_lateReplacementResetsStatusToNormalFromActualPoint() {
        val res = engine.evaluate(
            oilInput(
                currentKm = 26800.0,
                lastDoneKm = 26800.0,
                lastDoneDate = LocalDate.of(2026, 8, 1),
                today = LocalDate.of(2026, 8, 1)
            )
        )
        assertEquals(MaintenanceStatus.NORMAL, res.status)
        assertEquals(31800.0, res.targetOdometerKm!!, 0.001)
        assertEquals(LocalDate.of(2027, 2, 1), res.targetDate)
    }

    // TC-07: Interval diubah dari 5.000 km menjadi 4.000 km saat kendaraan di 24.200 km -> langsung OVERDUE
    @Test
    fun tc07_intervalShortenedImmediatelyRecomputesToOverdue() {
        val res = engine.evaluate(
            oilInput(
                currentKm = 24200.0,
                intervalKm = 4000.0,
                today = LocalDate.of(2026, 3, 1)
            )
        )
        assertEquals(MaintenanceStatus.OVERDUE, res.status)
        assertEquals(24000.0, res.targetOdometerKm!!, 0.001)
        assertEquals(-200.0, res.remainingKm!!, 0.001)
    }

    // TC-08: Kendaraan jarang digunakan (baru jalan 400 km tapi sisa 11 hari <= 14 hari) -> APPROACHING (TIME)
    @Test
    fun tc08_rarelyUsedVehicleTriggersApproachingByTime() {
        val res = engine.evaluate(oilInput(currentKm = 20400.0, today = LocalDate.of(2026, 6, 20)))
        assertEquals(MaintenanceStatus.APPROACHING, res.status)
        assertEquals(TriggerSource.TIME, res.triggerSource)
        assertEquals(11L, res.remainingDays)
    }

    // TC-16: Odometer direset (99.999 -> 0 -> 3.000 km = 102.999 km kumulatif), oli terakhir di 98.000 km
    @Test
    fun tc16_odometerResetUsesCumulativeDistanceAccurately() {
        val res = engine.evaluate(
            MaintenanceCalculationInput(
                vehicleType = VehicleType.MOTORCYCLE,
                currentOdometerKm = 3000.0,
                currentCumulativeKm = 102999.0,
                trackingMode = MaintenanceTrackingMode.KM_ONLY,
                lastDoneOdometerKm = 98000.0,
                lastDoneCumulativeKm = 98000.0,
                lastDoneDate = LocalDate.of(2026, 1, 1),
                lastConditionStatus = null,
                intervalKm = 5000.0,
                intervalMonths = null,
                intervalDays = null,
                today = LocalDate.of(2026, 3, 1),
                thresholds = defaultThresholds
            )
        )
        assertEquals(MaintenanceStatus.APPROACHING, res.status)
        assertEquals(4999.0, res.distanceSinceLastKm!!, 0.001)
        assertEquals(1.0, res.remainingKm!!, 0.001)
        assertEquals(3001.0, res.targetOdometerKm!!, 0.001)
    }

    // TC-17a: TIME_ONLY (Minyak Rem 24 bulan) mengabaikan dimensi KM
    @Test
    fun tc17_timeOnlyIgnoresKmDimensionCompletely() {
        val res = engine.evaluate(
            MaintenanceCalculationInput(
                vehicleType = VehicleType.CAR,
                currentOdometerKm = 95000.0,
                currentCumulativeKm = 95000.0,
                trackingMode = MaintenanceTrackingMode.TIME_ONLY,
                lastDoneOdometerKm = 20000.0,
                lastDoneCumulativeKm = 20000.0,
                lastDoneDate = LocalDate.of(2026, 1, 1),
                lastConditionStatus = null,
                intervalKm = null,
                intervalMonths = 24,
                intervalDays = null,
                today = LocalDate.of(2026, 6, 1),
                thresholds = defaultThresholds
            )
        )
        assertNull(res.kmStatus)
        assertNull(res.targetOdometerKm)
        assertEquals(MaintenanceStatus.NORMAL, res.status)
        assertEquals(LocalDate.of(2028, 1, 1), res.targetDate)
    }

    // TC-17b: CONDITION_BASED dengan NEEDS_REPAIR langsung OVERDUE
    @Test
    fun tc17_conditionBasedNeedsRepairReturnsOverdue() {
        val res = engine.evaluate(
            MaintenanceCalculationInput(
                vehicleType = VehicleType.BICYCLE,
                currentOdometerKm = 200.0,
                currentCumulativeKm = 200.0,
                trackingMode = MaintenanceTrackingMode.CONDITION_BASED,
                lastDoneOdometerKm = 100.0,
                lastDoneCumulativeKm = 100.0,
                lastDoneDate = LocalDate.of(2026, 12, 1),
                lastConditionStatus = ConditionStatus.NEEDS_REPAIR,
                intervalKm = null,
                intervalMonths = 3,
                intervalDays = null,
                today = LocalDate.of(2026, 12, 10),
                thresholds = defaultThresholds
            )
        )
        assertEquals(MaintenanceStatus.OVERDUE, res.status)
        assertEquals(TriggerSource.CONDITION, res.triggerSource)
    }

    // Edge case: BOTH KM and TIME overdue simultaneously -> triggerSource = BOTH
    @Test
    fun bothKmAndTimeOverdueReturnsTriggerBoth() {
        val res = engine.evaluate(oilInput(currentKm = 26000.0, today = LocalDate.of(2026, 8, 1)))
        assertEquals(MaintenanceStatus.OVERDUE, res.status)
        assertEquals(TriggerSource.BOTH, res.triggerSource)
    }

    // Edge case: Anomali odometer (currentCumulativeKm < lastDoneCumulativeKm)
    @Test
    fun odometerAnomalyFlagsWarningWithoutNegativeProgress() {
        val res = engine.evaluate(oilInput(currentKm = 18000.0, today = LocalDate.of(2026, 2, 1)))
        assertTrue(res.hasOdometerAnomaly)
        assertEquals(0.0, res.distanceSinceLastKm!!, 0.001)
        assertEquals(0.0, res.kmProgress!!, 0.001)
        assertFalse(res.overallProgress < 0f)
    }

    private fun oilInput(
        currentKm: Double,
        lastDoneKm: Double = 20000.0,
        lastDoneDate: LocalDate = LocalDate.of(2026, 1, 1),
        intervalKm: Double = 5000.0,
        intervalMonths: Int = 6,
        today: LocalDate
    ) = MaintenanceCalculationInput(
        vehicleType = VehicleType.CAR,
        currentOdometerKm = currentKm,
        currentCumulativeKm = currentKm,
        trackingMode = MaintenanceTrackingMode.KM_AND_TIME,
        lastDoneOdometerKm = lastDoneKm,
        lastDoneCumulativeKm = lastDoneKm,
        lastDoneDate = lastDoneDate,
        lastConditionStatus = null,
        intervalKm = intervalKm,
        intervalMonths = intervalMonths,
        intervalDays = null,
        today = today,
        thresholds = defaultThresholds
    )
}
