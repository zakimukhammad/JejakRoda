package com.ezlab.jejakroda.domain.report

import com.ezlab.jejakroda.domain.model.ReportData
import java.util.Locale

/**
 * Generator laporan CSV sesuai standar RFC 4180 dengan UTF-8 BOM
 * agar kompatibel penuh di Microsoft Excel, LibreOffice, dan Google Sheets.
 */
class CsvReportGenerator {

    fun generate(report: ReportData): String {
        val sb = StringBuilder()
        // UTF-8 BOM agar Excel mendeteksi encoding UTF-8 secara otomatis
        sb.append('\uFEFF')
        sb.appendLine("Tanggal,Kendaraan,Kategori,Sumber,Judul Transaksi,Nominal,Catatan")

        report.exportRows.forEach { row ->
            val fields = listOf(
                row.date.toString(),
                row.vehicleName,
                row.categoryName,
                row.sourceLabel,
                row.title,
                formatPlainAmount(row.amount),
                row.notes.orEmpty()
            )
            sb.appendLine(fields.joinToString(",") { escapeCsvField(it) })
        }
        return sb.toString()
    }

    fun escapeCsvField(value: String): String {
        val needsQuoting = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        if (!needsQuoting) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun formatPlainAmount(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            amount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount)
        }
    }
}
