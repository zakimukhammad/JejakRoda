package com.ezlab.jejakroda.domain.model

import java.time.LocalDate

data class ExpenseCategory(
    val id: String,
    val code: String?,
    val name: String,
    val iconName: String,
    val colorHex: String,
    val isSystemDefault: Boolean = false,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0
)

data class Expense(
    val id: String,
    val vehicleId: String,
    val categoryId: String,
    val sourceType: ExpenseSourceType,
    val serviceRecordId: String? = null,
    val documentId: String? = null,
    val fuelLogId: String? = null,
    val title: String,
    val amount: Double,
    val expenseDate: LocalDate,
    val notes: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class ExpenseItemDetails(
    val expense: Expense,
    val vehicleName: String,
    val category: ExpenseCategory
)

enum class ExpensePeriodFilter {
    THIS_MONTH,
    LAST_3_MONTHS,
    THIS_YEAR,
    ALL
}

data class ExpenseFilter(
    val vehicleId: String? = null,
    val categoryId: String? = null,
    val period: ExpensePeriodFilter = ExpensePeriodFilter.THIS_MONTH
)

data class CategoryExpenseBreakdown(
    val category: ExpenseCategory,
    val totalAmount: Double,
    val percentage: Float,
    val transactionCount: Int
)

data class VehicleExpenseBreakdown(
    val vehicleId: String,
    val vehicleName: String,
    val totalAmount: Double,
    val transactionCount: Int
)

data class ExpenseSummary(
    val filteredTotal: Double = 0.0,
    val thisMonthTotal: Double = 0.0,
    val thisYearTotal: Double = 0.0,
    val transactionCount: Int = 0,
    val byCategory: List<CategoryExpenseBreakdown> = emptyList(),
    val byVehicle: List<VehicleExpenseBreakdown> = emptyList()
)
