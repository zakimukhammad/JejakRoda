package com.ezlab.jejakroda.domain.usecase.report

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import com.ezlab.jejakroda.domain.model.MonthlyExpensePoint
import com.ezlab.jejakroda.domain.model.ReportData
import com.ezlab.jejakroda.domain.model.ReportExportFormat
import com.ezlab.jejakroda.domain.model.ReportExportRow
import com.ezlab.jejakroda.domain.model.ReportPeriodFilter
import com.ezlab.jejakroda.domain.model.TopReplacedComponent
import com.ezlab.jejakroda.domain.model.VehicleCostComparison
import com.ezlab.jejakroda.domain.repository.ExpenseRepository
import com.ezlab.jejakroda.domain.repository.MaintenanceRepository
import com.ezlab.jejakroda.domain.repository.ReportRepository
import com.ezlab.jejakroda.domain.repository.ServiceRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class GenerateReportDataUseCase(
    private val vehicleRepository: VehicleRepository,
    private val expenseRepository: ExpenseRepository,
    private val serviceRepository: ServiceRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    operator fun invoke(
        vehicleId: String? = null,
        period: ReportPeriodFilter = ReportPeriodFilter.THIS_YEAR
    ): Flow<ReportData> {
        val today = dateTimeProvider.today()
        val (startDate, endDate) = resolveBounds(period, today)
        val monthStart = today.withDayOfMonth(1)
        val yearStart = today.withDayOfYear(1)

        return combine(
            vehicleRepository.observeVehicles(includeArchived = true),
            expenseRepository.observeExpenses(
                vehicleId = vehicleId,
                categoryId = null,
                startDate = startDate,
                endDate = endDate
            ),
            expenseRepository.observeCategories(includeArchived = true),
            serviceRepository.observeServiceRecords(vehicleId),
            combine(
                maintenanceRepository.observeLogsByVehicleOrAll(vehicleId),
                expenseRepository.observeTotalAmountBetween(vehicleId, monthStart, today),
                expenseRepository.observeTotalAmountBetween(vehicleId, yearStart, today)
            ) { logs, monthTotal, yearTotal -> Triple(logs, monthTotal, yearTotal) }
        ) { allVehicles, expenses, categories, allServices, (allMaintLogs, monthTotal, yearTotal) ->
            val activeVehicles = allVehicles.filter { !it.isArchived }
            val vehiclesById = allVehicles.associateBy { it.id }
            val categoriesById = categories.associateBy { it.id }

            val filteredServices = allServices.filter { srv ->
                (startDate == null || !srv.serviceDate.isBefore(startDate)) &&
                    (endDate == null || !srv.serviceDate.isAfter(endDate))
            }
            val filteredMaintLogs = allMaintLogs.filter { log ->
                (startDate == null || !log.performedDate.isBefore(startDate)) &&
                    (endDate == null || !log.performedDate.isAfter(endDate))
            }

            val scopedVehicles = if (vehicleId != null) {
                allVehicles.filter { it.id == vehicleId }
            } else {
                activeVehicles
            }

            val totalDistanceKm = scopedVehicles.sumOf {
                (it.currentCumulativeKm - it.initialOdometerKm).coerceAtLeast(0.0)
            }
            val totalExpense = expenses.sumOf { it.amount }
            val serviceCount = filteredServices.size
            val avgServiceCost = if (serviceCount > 0) {
                filteredServices.sumOf { it.totalCost } / serviceCount
            } else {
                0.0
            }

            // Tren bulanan 6 bulan terakhir (atau sesuai periode)
            val monthsCount = when (period) {
                ReportPeriodFilter.THIS_MONTH -> 1
                ReportPeriodFilter.LAST_6_MONTHS -> 6
                ReportPeriodFilter.THIS_YEAR -> today.monthValue
                ReportPeriodFilter.ALL -> 6
            }.coerceAtLeast(1)

            val localeId = Locale("id", "ID")
            val expensesByMonth = expenses.groupBy { YearMonth.from(it.expenseDate) }
            val currentYm = YearMonth.from(today)
            val monthlyTrend = ((monthsCount - 1) downTo 0).map { offset ->
                val ym = currentYm.minusMonths(offset.toLong())
                val monthShort = ym.month.getDisplayName(TextStyle.SHORT, localeId)
                MonthlyExpensePoint(
                    yearMonth = ym,
                    label = monthShort,
                    totalAmount = expensesByMonth[ym]?.sumOf { it.amount } ?: 0.0
                )
            }

            // Perbandingan biaya antar kendaraan
            val expensesByVehicle = expenses.groupBy { it.vehicleId }
            val servicesByVehicle = filteredServices.groupBy { it.vehicleId }
            val comparisons = scopedVehicles.map { v ->
                val vExps = expensesByVehicle[v.id].orEmpty()
                val vSrvs = servicesByVehicle[v.id].orEmpty()
                val srvExp = vExps.filter { it.sourceType == ExpenseSourceType.SERVICE_RECORD }.sumOf { it.amount }
                val fuelExp = vExps.filter { it.sourceType == ExpenseSourceType.FUEL_LOG }.sumOf { it.amount }
                val tot = vExps.sumOf { it.amount }
                VehicleCostComparison(
                    vehicleId = v.id,
                    vehicleName = v.name,
                    vehicleType = v.vehicleType,
                    totalExpense = tot,
                    serviceExpense = srvExp,
                    fuelExpense = fuelExp,
                    otherExpense = (tot - srvExp - fuelExp).coerceAtLeast(0.0),
                    totalDistanceKm = (v.currentCumulativeKm - v.initialOdometerKm).coerceAtLeast(0.0),
                    serviceCount = vSrvs.size,
                    averageServiceCost = if (vSrvs.isNotEmpty()) vSrvs.sumOf { it.totalCost } / vSrvs.size else 0.0
                )
            }.sortedByDescending { it.totalExpense }

            // Top 5 komponen paling sering diganti
            val topComponents = filteredMaintLogs
                .groupBy { it.componentNameSnapshot.trim() }
                .entries
                .filter { it.key.isNotEmpty() }
                .map { (name, logs) ->
                    TopReplacedComponent(
                        componentName = name,
                        replacementCount = logs.size,
                        totalCost = logs.sumOf { it.cost }
                    )
                }
                .sortedWith(
                    compareByDescending<TopReplacedComponent> { it.replacementCount }
                        .thenByDescending { it.totalCost }
                )
                .take(5)

            val exportRows = expenses.map { exp ->
                ReportExportRow(
                    date = exp.expenseDate,
                    vehicleName = vehiclesById[exp.vehicleId]?.name ?: "Kendaraan",
                    categoryName = categoriesById[exp.categoryId]?.name ?: "Lainnya",
                    sourceLabel = when (exp.sourceType) {
                        ExpenseSourceType.SERVICE_RECORD -> "Servis"
                        ExpenseSourceType.FUEL_LOG -> "BBM"
                        ExpenseSourceType.DOCUMENT_RENEWAL -> "Perpanjangan Dokumen"
                        ExpenseSourceType.MANUAL -> "Manual"
                    },
                    title = exp.title,
                    amount = exp.amount,
                    notes = exp.notes
                )
            }

            ReportData(
                period = period,
                vehicleFilterId = vehicleId,
                vehicleFilterLabel = vehicleId?.let { vehiclesById[it]?.name } ?: "Semua Kendaraan",
                generatedDate = today,
                totalExpense = totalExpense,
                thisMonthExpense = monthTotal,
                thisYearExpense = yearTotal,
                totalDistanceKm = totalDistanceKm,
                serviceCount = serviceCount,
                averageServiceCost = avgServiceCost,
                monthlyTrend = monthlyTrend,
                vehicleComparisons = comparisons,
                topComponents = topComponents,
                exportRows = exportRows
            )
        }
    }

    private fun resolveBounds(period: ReportPeriodFilter, today: LocalDate): Pair<LocalDate?, LocalDate?> =
        when (period) {
            ReportPeriodFilter.THIS_MONTH -> today.withDayOfMonth(1) to today
            ReportPeriodFilter.LAST_6_MONTHS -> today.minusMonths(6) to today
            ReportPeriodFilter.THIS_YEAR -> today.withDayOfYear(1) to today
            ReportPeriodFilter.ALL -> null to null
        }
}

class ExportReportUseCase(
    private val reportRepository: ReportRepository
) {
    suspend fun exportToUri(
        report: ReportData,
        format: ReportExportFormat,
        currencyCode: CurrencyCode,
        distanceUnit: DistanceUnit,
        destinationUriString: String
    ): AppResult<Unit> = reportRepository.exportToUri(
        report = report,
        format = format,
        currencyCode = currencyCode,
        distanceUnit = distanceUnit,
        destinationUriString = destinationUriString
    )

    suspend fun createShareablePath(
        report: ReportData,
        format: ReportExportFormat,
        currencyCode: CurrencyCode,
        distanceUnit: DistanceUnit
    ): AppResult<String> = reportRepository.createShareableReportPath(
        report = report,
        format = format,
        currencyCode = currencyCode,
        distanceUnit = distanceUnit
    )
}
