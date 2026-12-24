package com.ezlab.jejakroda.data.local.database

import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.VehicleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RoomConvertersAndFormattersTest {

    private val converters = Converters()

    @Test
    fun localDateRoundTripUsesIso8601TimezoneIndependentFormat() {
        val date = LocalDate.of(2026, 7, 1)
        val serialized = converters.fromLocalDate(date)
        assertEquals("2026-07-01", serialized)
        assertEquals(date, converters.toLocalDate(serialized))
        assertNull(converters.fromLocalDate(null))
        assertNull(converters.toLocalDate(null))
    }

    @Test
    fun vehicleTypeConverterRoundTrip() {
        assertEquals("BICYCLE", converters.fromVehicleType(VehicleType.BICYCLE))
        assertEquals(VehicleType.MOTORCYCLE, converters.toVehicleType("MOTORCYCLE"))
    }

    @Test
    fun formattersProduceIndonesianCurrencyAndDistanceStrings() {
        assertEquals("25.000 km", Formatters.formatDistance(25000.0, DistanceUnit.KM))
        assertEquals("15,5 km", Formatters.formatDistance(15.5, DistanceUnit.KM, allowDecimal = true))
        assertEquals("Rp 550.000", Formatters.formatCurrency(550000.0, CurrencyCode.IDR))
    }
}
