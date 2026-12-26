package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.AppPreferences
import com.ezlab.jejakroda.domain.model.EvaluatedMaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.OdometerLog
import com.ezlab.jejakroda.domain.model.TriggerSource
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ServicePredictionEngineTest {

    private val odoCalc = OdometerMetricsCalculator()
    private val maintenanceEngine = MaintenanceCalculationEngine()
    private val predictionEngine = ServicePredictionEngine(odoCalc)
    private val today = LocalDate.of(2026, 12, 26)

    private fun vehicle(km: Double) = Vehicle(
        id = "v1",
        name = "Avanza",
        vehicleType = VehicleType.CAR,
        brand = "Toyota",
        model = "Avanza",
        manufactureYear = 2022,
        initialOdometerKm = 10_000.0,
        currentOdometerKm = km,
        currentCumulativeKm = km,
        createdAt = 1L,
        updatedAt = 1L
    )

    private fun evaluatedSchedule(
        kmNow: Double,
        mode: MaintenanceTrackingMode = MaintenanceTrackingMode.KM_AND_TIME,
        intervalKm: Double? = 5_000.0,
        intervalMonths: Int? = 6,
        lastDoneKm: Double = 20_000.0,
        lastDoneDate: LocalDate = LocalDate.of(2026, 11, 1)
    ): EvaluatedMaintenanceSchedule {
        val v = vehicle(kmNow)
        val sched = MaintenanceSchedule(
            id = "s1",
            vehicleId = v.id,
            customName = "Oli Mesin",
            trackingMode = mode,
            intervalKm = intervalKm,
            intervalMonths = intervalMonths,
            lastDoneOdometerKm = lastDoneKm,
            lastDoneCumulativeKm = lastDoneKm,
            lastDoneDate = lastDoneDate,
            createdAt = 1L,
            updatedAt = 1L
        )
        val eval = maintenanceEngine.evaluateSchedule(v, sched, today, AppPreferences())
        return EvaluatedMaintenanceSchedule(schedule = sched, vehicle = v, evaluation = eval)
    }

    private fun odoLog(id: String, date: LocalDate, km: Double) = OdometerLog(
        id = id,
        vehicleId = "v1",
        odometerKm = km,
        cumulativeDistanceKm = km,
        deltaKm = 0.0,
        entryType = OdometerEntryType.REGULAR,
        recordedDate = date,
        recordedAt = date.toEpochDay() * 86_400_000L,
        createdAt = 1L,
        updatedAt = 1L
    )

    @Test
    fun predictsEarlierKmDateWhenDailyUsageIsHigh() {
        // Rata-rata 100 km/hari (2000 km dalam 20 hari). Sisa 3000 km => 30 hari dari 26 Des = 25 Jan 2027
        // Target waktu 1 Mei 2027 => KM lebih cepat!
        val logs = listOf(
            odoLog("o1", today.minusDays(20), 20_000.0),
            odoLog("o2", today, 22_000.0)
        )
        val pred = predictionEngine.predict(evaluatedSchedule(kmNow = 22_000.0), logs, today)
        assertTrue(pred.hasSufficientData)
        assertEquals(TriggerSource.KM, pred.predictedSource)
        assertEquals(today.plusDays(30), pred.predictedDate)
        assertEquals(100.0, pred.averageDailyKm!!, 0.01)
    }

    @Test
    fun predictsTimeDateWhenVehicleIsRarelyUsed() {
        // Rata-rata 0.2 km/hari (< 0.5 km/hari) -> mengacu pada target tanggal 1 Mei 2027
        val logs = listOf(
            odoLog("o1", today.minusDays(20), 20_000.0),
            odoLog("o2", today, 20_004.0)
        )
        val pred = predictionEngine.predict(evaluatedSchedule(kmNow = 20_004.0), logs, today)
        assertTrue(pred.hasSufficientData)
        assertEquals(TriggerSource.TIME, pred.predictedSource)
        assertEquals(LocalDate.of(2027, 5, 1), pred.predictedDate)
    }

    @Test
    fun kmOnlyReturnsInsufficientDataWhenOdometerSpanLessThan7Days() {
        val logs = listOf(
            odoLog("o1", today.minusDays(3), 20_000.0),
            odoLog("o2", today, 20_300.0)
        )
        val eval = evaluatedSchedule(
            kmNow = 20_300.0,
            mode = MaintenanceTrackingMode.KM_ONLY,
            intervalMonths = null
        )
        val pred = predictionEngine.predict(eval, logs, today)
        assertFalse(pred.hasSufficientData)
        assertNull(pred.predictedDate)
        assertNotNull(pred.infoMessage)
    }
}
