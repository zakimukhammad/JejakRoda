package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.Expense
import com.ezlab.jejakroda.domain.model.ExpenseCategory
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface ExpenseRepository {
    fun observeCategories(includeArchived: Boolean = false): Flow<List<ExpenseCategory>>
    fun observeExpenses(
        vehicleId: String? = null,
        categoryId: String? = null,
        startDate: LocalDate? = null,
        endDate: LocalDate? = null
    ): Flow<List<Expense>>

    fun observeTotalAmountBetween(
        vehicleId: String?,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<Double>

    suspend fun getExpenseById(id: String): Expense?
    suspend fun saveManualExpense(expense: Expense): AppResult<Expense>
    suspend fun deleteManualExpense(expenseId: String): AppResult<Unit>

    suspend fun saveCustomCategory(category: ExpenseCategory): AppResult<ExpenseCategory>
    suspend fun setCategoryArchived(categoryId: String, archived: Boolean): AppResult<Unit>

    /**
     * Menghapus kategori kustom secara permanen jika belum pernah dipakai transaksi,
     * atau mengarsipkannya (soft-archive) jika sudah memiliki riwayat pengeluaran (`ON DELETE RESTRICT`).
     * Mengembalikan `true` jika dihapus permanen, `false` jika diarsipkan.
     */
    suspend fun deleteOrArchiveCustomCategory(categoryId: String): AppResult<Boolean>
}
