package com.ezlab.jejakroda.domain.model

import java.time.LocalDate
import java.time.YearMonth

enum class ReportPeriodFilter {
    THIS_MONTH,
    LAST_6_MONTHS,
    THIS_YEAR,
    ALL
}

enum class ReportExportFormat(val extension: String, val mimeType: String) {
    PDF("pdf", "application/pdf"),
    CSV("csv", "text/csv")
}

data class MonthlyExpensePoint(
    val yearMonth: YearMonth,
    val label: String,
    val totalAmount: Double
)

data class VehicleCostComparison(
    val vehicleId: String,
    val vehicleName: String,
    val vehicleType: VehicleType,
    val totalExpense: Double,
    val serviceExpense: Double,
    val fuelExpense: Double,
    val otherExpense: Double,
    val totalDistanceKm: Double,
    val serviceCount: Int,
    val averageServiceCost: Double
)

data class TopReplacedComponent(
    val componentName: String,
    val replacementCount: Int,
    val totalCost: Double
)

data class ReportExportRow(
    val date: LocalDate,
    val vehicleName: String,
    val categoryName: String,
    val sourceLabel: String,
    val title: String,
    val amount: Double,
    val notes: String?
)

data class ReportData(
    val period: ReportPeriodFilter = ReportPeriodFilter.THIS_YEAR,
    val vehicleFilterId: String? = null,
    val vehicleFilterLabel: String = "Semua Kendaraan",
    val generatedDate: LocalDate = LocalDate.now(),
    val totalExpense: Double = 0.0,
    val thisMonthExpense: Double = 0.0,
    val thisYearExpense: Double = 0.0,
    val totalDistanceKm: Double = 0.0,
    val serviceCount: Int = 0,
    val averageServiceCost: Double = 0.0,
    val monthlyTrend: List<MonthlyExpensePoint> = emptyList(),
    val vehicleComparisons: List<VehicleCostComparison> = emptyList(),
    val topComponents: List<TopReplacedComponent> = emptyList(),
    val exportRows: List<ReportExportRow> = emptyList()
)
