package com.ezlab.jejakroda.core.common

import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

object Formatters {
    private val localeId = Locale("in", "ID")
    private val decimalSymbolsId = DecimalFormatSymbols(localeId).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val integerFormat = DecimalFormat("#,##0", decimalSymbolsId)
    private val oneDecimalFormat = DecimalFormat("#,##0.#", decimalSymbolsId)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", localeId)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", localeId)

    fun formatDistance(
        distanceKm: Double,
        unit: DistanceUnit = DistanceUnit.KM,
        allowDecimal: Boolean = false
    ): String {
        val converted = distanceKm * unit.kmConversionFactor
        val formattedNumber = if (allowDecimal) {
            oneDecimalFormat.format(converted)
        } else {
            integerFormat.format(converted.roundToLong())
        }
        return "$formattedNumber ${unit.symbol}"
    }

    fun formatCurrency(
        amount: Double,
        currencyCode: CurrencyCode = CurrencyCode.IDR
    ): String {
        val formatted = integerFormat.format(amount.roundToLong())
        return "${currencyCode.symbol} $formatted"
    }

    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)

    fun formatFullDate(date: LocalDate): String = date.format(fullDateFormatter)
}
