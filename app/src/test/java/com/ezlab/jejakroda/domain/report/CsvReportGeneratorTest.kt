package com.ezlab.jejakroda.domain.report

import com.ezlab.jejakroda.domain.model.ReportData
import com.ezlab.jejakroda.domain.model.ReportExportRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CsvReportGeneratorTest {

    private val generator = CsvReportGenerator()

    @Test
    fun generatesUtf8BomAndEscapesCommasQuotesAndNewlinesPerRfc4180() {
        val report = ReportData(
            generatedDate = LocalDate.of(2026, 12, 26),
            exportRows = listOf(
                ReportExportRow(
                    date = LocalDate.of(2026, 12, 20),
                    vehicleName = "Avanza, Keluarga",
                    categoryName = "Servis Rutin",
                    sourceLabel = "Servis",
                    title = "Ganti Oli \"Full Synthetic\"",
                    amount = 450_000.0,
                    notes = "Baris 1\nBaris 2"
                ),
                ReportExportRow(
                    date = LocalDate.of(2026, 12, 25),
                    vehicleName = "Vario 160",
                    categoryName = "Bahan Bakar",
                    sourceLabel = "BBM",
                    title = "Isi Pertamax",
                    amount = 58_500.5,
                    notes = null
                )
            )
        )

        val csv = generator.generate(report)
        assertTrue(csv.startsWith("\uFEFFTanggal,Kendaraan,Kategori,Sumber,Judul Transaksi,Nominal,Catatan"))
        assertTrue(csv.contains("\"Avanza, Keluarga\""))
        assertTrue(csv.contains("\"Ganti Oli \"\"Full Synthetic\"\"\""))
        assertTrue(csv.contains("\"Baris 1\nBaris 2\""))
        assertTrue(csv.contains("450000"))
        assertTrue(csv.contains("58500.50"))
    }

    @Test
    fun plainFieldWithoutSpecialCharsIsNotQuoted() {
        assertEquals("Pertamax 92", generator.escapeCsvField("Pertamax 92"))
    }
}
