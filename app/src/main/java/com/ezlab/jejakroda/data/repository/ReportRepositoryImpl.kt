package com.ezlab.jejakroda.data.repository

import android.content.Context
import android.net.Uri
import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.data.report.PdfReportGenerator
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ReportData
import com.ezlab.jejakroda.domain.model.ReportExportFormat
import com.ezlab.jejakroda.domain.report.CsvReportGenerator
import com.ezlab.jejakroda.domain.repository.ReportRepository
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ReportRepositoryImpl(
    private val context: Context,
    private val csvReportGenerator: CsvReportGenerator,
    private val pdfReportGenerator: PdfReportGenerator,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) : ReportRepository {

    override suspend fun exportToUri(
        report: ReportData,
        format: ReportExportFormat,
        currencyCode: CurrencyCode,
        distanceUnit: DistanceUnit,
        destinationUriString: String
    ): AppResult<Unit> = withContext(dispatchers.io) {
        try {
            val uri = Uri.parse(destinationUriString)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                when (format) {
                    ReportExportFormat.CSV -> {
                        val content = csvReportGenerator.generate(report)
                        out.write(content.toByteArray(Charsets.UTF_8))
                        out.flush()
                    }
                    ReportExportFormat.PDF -> {
                        pdfReportGenerator.generateToStream(report, currencyCode, distanceUnit, out)
                    }
                }
            } ?: return@withContext AppResult.Error(AppError.Storage("Tidak dapat menulis ke file tujuan."))
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal mengekspor laporan $format", t)
            AppResult.Error(AppError.Storage("Gagal mengekspor laporan ${format.name}."))
        }
    }

    override suspend fun createShareableReportPath(
        report: ReportData,
        format: ReportExportFormat,
        currencyCode: CurrencyCode,
        distanceUnit: DistanceUnit
    ): AppResult<String> = withContext(dispatchers.io) {
        try {
            val dir = File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }
            val fileName = "jejak_roda_laporan_${report.generatedDate}.${format.extension}"
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { fos ->
                when (format) {
                    ReportExportFormat.CSV -> {
                        fos.write(csvReportGenerator.generate(report).toByteArray(Charsets.UTF_8))
                        fos.flush()
                    }
                    ReportExportFormat.PDF -> {
                        pdfReportGenerator.generateToStream(report, currencyCode, distanceUnit, fos)
                    }
                }
            }
            AppResult.Success(outFile.absolutePath)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal membuat file share laporan $format", t)
            AppResult.Error(AppError.Storage("Gagal menyiapkan file laporan untuk dibagikan."))
        }
    }

    companion object {
        private const val TAG = "ReportRepositoryImpl"
    }
}
