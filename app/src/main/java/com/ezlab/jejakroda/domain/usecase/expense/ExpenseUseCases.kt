package com.ezlab.jejakroda.domain.usecase.expense

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.CategoryExpenseBreakdown
import com.ezlab.jejakroda.domain.model.Expense
import com.ezlab.jejakroda.domain.model.ExpenseCategory
import com.ezlab.jejakroda.domain.model.ExpenseFilter
import com.ezlab.jejakroda.domain.model.ExpenseItemDetails
import com.ezlab.jejakroda.domain.model.ExpensePeriodFilter
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import com.ezlab.jejakroda.domain.model.ExpenseSummary
import com.ezlab.jejakroda.domain.model.VehicleExpenseBreakdown
import com.ezlab.jejakroda.domain.repository.ExpenseRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.util.UUID

class ObserveExpenseCategoriesUseCase(
    private val expenseRepository: ExpenseRepository
) {
    operator fun invoke(includeArchived: Boolean = false): Flow<List<ExpenseCategory>> =
        expenseRepository.observeCategories(includeArchived)
}

data class ExpenseDashboardData(
    val items: List<ExpenseItemDetails>,
    val summary: ExpenseSummary
)

class ObserveExpenseSummaryUseCase(
    private val expenseRepository: ExpenseRepository,
    private val vehicleRepository: VehicleRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    operator fun invoke(filter: ExpenseFilter): Flow<ExpenseDashboardData> {
        val today = dateTimeProvider.today()
        val (startDate, endDate) = resolvePeriodBounds(filter.period, today)
        val monthStart = today.withDayOfMonth(1)
        val yearStart = today.withDayOfYear(1)

        return combine(
            expenseRepository.observeExpenses(
                vehicleId = filter.vehicleId,
                categoryId = filter.categoryId,
                startDate = startDate,
                endDate = endDate
            ),
            expenseRepository.observeCategories(includeArchived = true),
            vehicleRepository.observeVehicles(includeArchived = true),
            expenseRepository.observeTotalAmountBetween(filter.vehicleId, monthStart, today),
            expenseRepository.observeTotalAmountBetween(filter.vehicleId, yearStart, today)
        ) { expenses, categories, vehicles, monthTotal, yearTotal ->
            val categoryById = categories.associateBy { it.id }
            val vehicleById = vehicles.associateBy { it.id }
            val fallbackCategory = ExpenseCategory(
                id = "unknown",
                code = "OTHER",
                name = "Lainnya",
                iconName = "more_horiz",
                colorHex = "#64748B"
            )

            val detailed = expenses.map { exp ->
                ExpenseItemDetails(
                    expense = exp,
                    vehicleName = vehicleById[exp.vehicleId]?.name ?: "Kendaraan",
                    category = categoryById[exp.categoryId] ?: fallbackCategory
                )
            }

            val total = detailed.sumOf { it.expense.amount }
            val byCategory = detailed
                .groupBy { it.category.id }
                .values
                .map { group ->
                    val sum = group.sumOf { it.expense.amount }
                    CategoryExpenseBreakdown(
                        category = group.first().category,
                        totalAmount = sum,
                        percentage = if (total > 0.0) (sum / total).toFloat() else 0f,
                        transactionCount = group.size
                    )
                }
                .sortedByDescending { it.totalAmount }

            val byVehicle = detailed
                .groupBy { it.expense.vehicleId }
                .values
                .map { group ->
                    VehicleExpenseBreakdown(
                        vehicleId = group.first().expense.vehicleId,
                        vehicleName = group.first().vehicleName,
                        totalAmount = group.sumOf { it.expense.amount },
                        transactionCount = group.size
                    )
                }
                .sortedByDescending { it.totalAmount }

            ExpenseDashboardData(
                items = detailed,
                summary = ExpenseSummary(
                    filteredTotal = total,
                    thisMonthTotal = monthTotal,
                    thisYearTotal = yearTotal,
                    transactionCount = detailed.size,
                    byCategory = byCategory,
                    byVehicle = byVehicle
                )
            )
        }
    }

    private fun resolvePeriodBounds(
        period: ExpensePeriodFilter,
        today: LocalDate
    ): Pair<LocalDate?, LocalDate?> = when (period) {
        ExpensePeriodFilter.THIS_MONTH -> today.withDayOfMonth(1) to today
        ExpensePeriodFilter.LAST_3_MONTHS -> today.minusMonths(3) to today
        ExpensePeriodFilter.THIS_YEAR -> today.withDayOfYear(1) to today
        ExpensePeriodFilter.ALL -> null to null
    }
}

class SaveExpenseUseCase(
    private val expenseRepository: ExpenseRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(
        existingId: String?,
        vehicleId: String,
        categoryId: String,
        title: String,
        amount: Double,
        expenseDate: LocalDate,
        notes: String?
    ): AppResult<Expense> {
        val cleanTitle = title.trim()
        if (vehicleId.isBlank()) {
            return AppResult.Error(AppError.Validation("vehicleId", "Kendaraan wajib dipilih."))
        }
        if (categoryId.isBlank()) {
            return AppResult.Error(AppError.Validation("categoryId", "Kategori pengeluaran wajib dipilih."))
        }
        if (cleanTitle.isEmpty()) {
            return AppResult.Error(AppError.Validation("title", "Judul pengeluaran wajib diisi."))
        }
        if (amount <= 0.0 || !amount.isFinite()) {
            return AppResult.Error(AppError.Validation("amount", "Nominal pengeluaran harus lebih dari 0."))
        }

        val existing = existingId?.let { expenseRepository.getExpenseById(it) }
        if (existing != null &&
            (existing.sourceType == ExpenseSourceType.SERVICE_RECORD || existing.sourceType == ExpenseSourceType.FUEL_LOG)
        ) {
            return AppResult.Error(
                AppError.Validation(
                    "sourceType",
                    "Pengeluaran otomatis dari Servis atau Catatan BBM hanya dapat diubah melalui layar asalnya agar tidak terjadi pencatatan ganda."
                )
            )
        }

        val now = dateTimeProvider.nowMillis()
        val expense = Expense(
            id = existing?.id ?: UUID.randomUUID().toString(),
            vehicleId = vehicleId,
            categoryId = categoryId,
            sourceType = existing?.sourceType ?: ExpenseSourceType.MANUAL,
            serviceRecordId = null,
            documentId = existing?.documentId,
            title = cleanTitle,
            amount = amount,
            expenseDate = expenseDate,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        return expenseRepository.saveManualExpense(expense)
    }
}

class DeleteExpenseUseCase(
    private val expenseRepository: ExpenseRepository
) {
    suspend operator fun invoke(expenseId: String): AppResult<Unit> {
        val existing = expenseRepository.getExpenseById(expenseId)
            ?: return AppResult.Error(AppError.NotFound("Pengeluaran", expenseId))
        if (existing.sourceType == ExpenseSourceType.SERVICE_RECORD || existing.sourceType == ExpenseSourceType.FUEL_LOG) {
            return AppResult.Error(
                AppError.Validation(
                    "sourceType",
                    "Pengeluaran otomatis dari Servis atau Catatan BBM hanya dapat dihapus dari layar asalnya."
                )
            )
        }
        return expenseRepository.deleteManualExpense(expenseId)
    }
}

class SaveExpenseCategoryUseCase(
    private val expenseRepository: ExpenseRepository
) {
    suspend operator fun invoke(
        existingId: String?,
        name: String,
        colorHex: String,
        iconName: String = "label"
    ): AppResult<ExpenseCategory> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return AppResult.Error(AppError.Validation("name", "Nama kategori wajib diisi."))
        }
        if (cleanName.length > 32) {
            return AppResult.Error(AppError.Validation("name", "Nama kategori maksimal 32 karakter."))
        }
        val category = ExpenseCategory(
            id = existingId ?: UUID.randomUUID().toString(),
            code = null,
            name = cleanName,
            iconName = iconName,
            colorHex = colorHex.ifBlank { "#0F172A" },
            isSystemDefault = false,
            isArchived = false,
            sortOrder = 0
        )
        return expenseRepository.saveCustomCategory(category)
    }
}

class ArchiveOrDeleteExpenseCategoryUseCase(
    private val expenseRepository: ExpenseRepository
) {
    suspend operator fun invoke(categoryId: String): AppResult<Boolean> =
        expenseRepository.deleteOrArchiveCustomCategory(categoryId)

    suspend fun setArchived(categoryId: String, archived: Boolean): AppResult<Unit> =
        expenseRepository.setCategoryArchived(categoryId, archived)
}
