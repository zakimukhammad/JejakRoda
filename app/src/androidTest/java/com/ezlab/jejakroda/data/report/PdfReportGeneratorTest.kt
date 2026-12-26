package com.ezlab.jejakroda.data.report

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ReportData
import com.ezlab.jejakroda.domain.model.ReportExportRow
import com.ezlab.jejakroda.domain.model.VehicleCostComparison
import com.ezlab.jejakroda.domain.model.VehicleType
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class PdfReportGeneratorTest {

    private val generator = PdfReportGenerator()

    @Test
    fun generatesValidMultiPagePdfForMoreThan50Rows() {
        val rows = (1..65).map { i ->
            ReportExportRow(
                date = LocalDate.of(2026, 12, 1).plusDays((i % 25).toLong()),
                vehicleName = "Avanza Keluarga",
                categoryName = "Servis Rutin",
                sourceLabel = "Servis",
                title = "Transaksi Perawatan #$i",
                amount = 100_000.0 + i * 5_000.0,
                notes = null
            )
        }
        val report = ReportData(
            generatedDate = LocalDate.of(2026, 12, 26),
            totalExpense = rows.sumOf { it.amount },
            serviceCount = 12,
            averageServiceCost = 350_000.0,
            totalDistanceKm = 18_500.0,
            vehicleComparisons = listOf(
                VehicleCostComparison(
                    vehicleId = "v1",
                    vehicleName = "Avanza Keluarga",
                    vehicleType = VehicleType.CAR,
                    totalExpense = rows.sumOf { it.amount },
                    serviceExpense = 4_200_000.0,
                    fuelExpense = 3_000_000.0,
                    otherExpense = 1_000_000.0,
                    totalDistanceKm = 18_500.0,
                    serviceCount = 12,
                    averageServiceCost = 350_000.0
                )
            ),
            exportRows = rows
        )

        val baos = ByteArrayOutputStream()
        val pageCount = generator.generateToStream(
            report = report,
            currencyCode = CurrencyCode.IDR,
            distanceUnit = DistanceUnit.KM,
            outputStream = baos
        )

        val pdfBytes = baos.toByteArray()
        assertTrue("Expected multi-page PDF for 65 rows, got $pageCount", pageCount >= 2)
        assertTrue("Expected non-empty PDF bytes", pdfBytes.size > 500)
        // Verifikasi magic header standar PDF (%PDF-)
        val header = String(pdfBytes.copyOfRange(0, 5), Charsets.US_ASCII)
        assertTrue("Header PDF tidak valid: $header", header == "%PDF-")
    }
}
