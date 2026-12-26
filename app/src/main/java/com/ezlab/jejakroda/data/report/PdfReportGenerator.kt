package com.ezlab.jejakroda.data.report

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ReportData
import java.io.OutputStream

/**
 * Generator laporan PDF multi-halaman ukuran A4 (595 x 842 pt) menggunakan Android native PdfDocument.
 * Berjalan 100% offline dengan pagination otomatis agar baris panjang tidak terpotong antar halaman.
 */
class PdfReportGenerator {

    fun generateToStream(
        report: ReportData,
        currencyCode: CurrencyCode,
        distanceUnit: DistanceUnit,
        outputStream: OutputStream
    ): Int {
        val document = PdfDocument()
        try {
            val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
            }
            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#84CC16")
            }
            val lightBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F1F5F9")
            }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }
            val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#A3E635")
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 8.5f
            }

            var pageNumber = 1
            var currentPage = document.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            var canvas = currentPage.canvas
            var y = 0f

            fun drawFooter(c: Canvas, num: Int) {
                c.drawLine(MARGIN_X, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 36f, dividerPaint)
                c.drawText(
                    "Jejak Roda — Catat. Rawat. Jalan Terus. • Dibuat ${Formatters.formatShortDate(report.generatedDate)}",
                    MARGIN_X,
                    PAGE_HEIGHT - 20f,
                    mutedPaint
                )
                val pageText = "Halaman $num"
                val w = mutedPaint.measureText(pageText)
                c.drawText(pageText, PAGE_WIDTH - MARGIN_X - w, PAGE_HEIGHT - 20f, mutedPaint)
            }

            fun startNewPage() {
                drawFooter(canvas, pageNumber)
                document.finishPage(currentPage)
                pageNumber++
                currentPage = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = currentPage.canvas
                y = MARGIN_TOP
            }

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > PAGE_HEIGHT - FOOTER_SAFE_HEIGHT) {
                    startNewPage()
                }
            }

            // 1. Header Brand Jejak Roda
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 76f, navyPaint)
            canvas.drawRect(0f, 72f, PAGE_WIDTH.toFloat(), 76f, accentPaint)
            canvas.drawText("JEJAK RODA — LAPORAN PERAWATAN KENDARAAN", MARGIN_X, 34f, headerTitlePaint)
            canvas.drawText(
                "Cakupan: ${report.vehicleFilterLabel} • Dicetak ${Formatters.formatFullDate(report.generatedDate)}",
                MARGIN_X,
                54f,
                headerSubPaint
            )
            y = 100f

            // 2. Ringkasan KPI
            canvas.drawText("Ringkasan Statistik", MARGIN_X, y, sectionPaint)
            y += 14f
            canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 66f, lightBgPaint)
            val col1 = MARGIN_X + 12f
            val col2 = MARGIN_X + 185f
            val col3 = MARGIN_X + 360f

            canvas.drawText("Total Pengeluaran", col1, y + 18f, mutedPaint)
            canvas.drawText(Formatters.formatCurrency(report.totalExpense, currencyCode), col1, y + 34f, bodyBoldPaint)
            canvas.drawText("Bulan Ini: ${Formatters.formatCurrency(report.thisMonthExpense, currencyCode)}", col1, y + 52f, mutedPaint)

            canvas.drawText("Frekuensi Servis", col2, y + 18f, mutedPaint)
            canvas.drawText("${report.serviceCount} kali", col2, y + 34f, bodyBoldPaint)
            canvas.drawText("Rata-rata: ${Formatters.formatCurrency(report.averageServiceCost, currencyCode)}", col2, y + 52f, mutedPaint)

            canvas.drawText("Total Jarak Tempuh", col3, y + 18f, mutedPaint)
            canvas.drawText(Formatters.formatDistance(report.totalDistanceKm, distanceUnit), col3, y + 34f, bodyBoldPaint)
            canvas.drawText("Tahun Ini: ${Formatters.formatCurrency(report.thisYearExpense, currencyCode)}", col3, y + 52f, mutedPaint)
            y += 88f

            // 3. Perbandingan Biaya Antar Kendaraan
            if (report.vehicleComparisons.isNotEmpty()) {
                ensureSpace(50f)
                canvas.drawText("Perbandingan Biaya per Kendaraan", MARGIN_X, y, sectionPaint)
                y += 16f
                canvas.drawText("Kendaraan", MARGIN_X, y, bodyBoldPaint)
                canvas.drawText("Servis", MARGIN_X + 170f, y, bodyBoldPaint)
                canvas.drawText("BBM", MARGIN_X + 275f, y, bodyBoldPaint)
                canvas.drawText("Total Biaya", MARGIN_X + 390f, y, bodyBoldPaint)
                y += 6f
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
                y += 14f

                report.vehicleComparisons.forEach { comp ->
                    ensureSpace(20f)
                    canvas.drawText(truncateText(comp.vehicleName, 26), MARGIN_X, y, bodyPaint)
                    canvas.drawText(Formatters.formatCurrency(comp.serviceExpense, currencyCode), MARGIN_X + 170f, y, bodyPaint)
                    canvas.drawText(Formatters.formatCurrency(comp.fuelExpense, currencyCode), MARGIN_X + 275f, y, bodyPaint)
                    canvas.drawText(Formatters.formatCurrency(comp.totalExpense, currencyCode), MARGIN_X + 390f, y, bodyBoldPaint)
                    y += 18f
                }
                y += 10f
            }

            // 4. Komponen Paling Sering Diganti
            if (report.topComponents.isNotEmpty()) {
                ensureSpace(50f)
                canvas.drawText("Komponen Paling Sering Diganti", MARGIN_X, y, sectionPaint)
                y += 16f
                report.topComponents.forEachIndexed { idx, comp ->
                    ensureSpace(18f)
                    canvas.drawText(
                        "${idx + 1}. ${truncateText(comp.componentName, 40)} — ${comp.replacementCount}x (${Formatters.formatCurrency(comp.totalCost, currencyCode)})",
                        MARGIN_X,
                        y,
                        bodyPaint
                    )
                    y += 16f
                }
                y += 12f
            }

            // 5. Tabel Rincian Transaksi (Multi-Halaman)
            ensureSpace(50f)
            canvas.drawText("Rincian Transaksi (${report.exportRows.size})", MARGIN_X, y, sectionPaint)
            y += 16f

            fun drawTxTableHeader() {
                canvas.drawRect(MARGIN_X, y - 11f, PAGE_WIDTH - MARGIN_X, y + 6f, lightBgPaint)
                canvas.drawText("Tanggal", MARGIN_X + 4f, y, bodyBoldPaint)
                canvas.drawText("Kendaraan", MARGIN_X + 74f, y, bodyBoldPaint)
                canvas.drawText("Kategori", MARGIN_X + 174f, y, bodyBoldPaint)
                canvas.drawText("Keterangan", MARGIN_X + 264f, y, bodyBoldPaint)
                canvas.drawText("Nominal", MARGIN_X + 432f, y, bodyBoldPaint)
                y += 16f
            }

            drawTxTableHeader()
            report.exportRows.forEach { row ->
                if (y + 18f > PAGE_HEIGHT - FOOTER_SAFE_HEIGHT) {
                    startNewPage()
                    drawTxTableHeader()
                }
                canvas.drawText(row.date.toString(), MARGIN_X + 4f, y, bodyPaint)
                canvas.drawText(truncateText(row.vehicleName, 16), MARGIN_X + 74f, y, bodyPaint)
                canvas.drawText(truncateText(row.categoryName, 14), MARGIN_X + 174f, y, bodyPaint)
                canvas.drawText(truncateText(row.title, 28), MARGIN_X + 264f, y, bodyPaint)
                canvas.drawText(Formatters.formatCurrency(row.amount, currencyCode), MARGIN_X + 432f, y, bodyBoldPaint)
                y += 16f
            }

            drawFooter(canvas, pageNumber)
            document.finishPage(currentPage)
            document.writeTo(outputStream)
            outputStream.flush()
            return pageNumber
        } finally {
            document.close()
        }
    }

    private fun truncateText(text: String, maxChars: Int): String {
        val clean = text.replace("\n", " ").trim()
        return if (clean.length <= maxChars) clean else clean.take(maxChars - 1) + "…"
    }

    companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        private const val MARGIN_X = 36f
        private const val MARGIN_TOP = 42f
        private const val FOOTER_SAFE_HEIGHT = 54f
    }
}
