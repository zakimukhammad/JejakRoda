package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ReportData
import com.ezlab.jejakroda.domain.model.ReportExportFormat

interface ReportRepository {
    suspend fun exportToUri(
        report: ReportData,
        format: ReportExportFormat,
        currencyCode: CurrencyCode,
        distanceUnit: DistanceUnit,
        destinationUriString: String
    ): AppResult<Unit>

    suspend fun createShareableReportPath(
        report: ReportData,
        format: ReportExportFormat,
        currencyCode: CurrencyCode,
        distanceUnit: DistanceUnit
    ): AppResult<String>
}
