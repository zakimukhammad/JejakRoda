package com.ezlab.jejakroda.data.repository

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.data.local.dao.ExpenseCategoryDao
import com.ezlab.jejakroda.data.local.dao.ExpenseDao
import com.ezlab.jejakroda.data.local.database.TransactionRunner
import com.ezlab.jejakroda.data.mapper.toDomain
import com.ezlab.jejakroda.data.mapper.toEntity
import com.ezlab.jejakroda.domain.model.Expense
import com.ezlab.jejakroda.domain.model.ExpenseCategory
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import com.ezlab.jejakroda.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

class ExpenseRepositoryImpl(
    private val expenseDao: ExpenseDao,
    private val expenseCategoryDao: ExpenseCategoryDao,
    private val transactionRunner: TransactionRunner,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) : ExpenseRepository {

    override fun observeCategories(includeArchived: Boolean): Flow<List<ExpenseCategory>> {
        val source = if (includeArchived) {
            expenseCategoryDao.observeAllCategories()
        } else {
            expenseCategoryDao.observeActiveCategories()
        }
        return source.map { list -> list.map { it.toDomain() } }
    }

    override fun observeExpenses(
        vehicleId: String?,
        categoryId: String?,
        startDate: LocalDate?,
        endDate: LocalDate?
    ): Flow<List<Expense>> {
        return expenseDao.observeFiltered(vehicleId, categoryId, startDate, endDate)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun observeTotalAmountBetween(
        vehicleId: String?,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<Double> = expenseDao.observeTotalAmountBetween(vehicleId, startDate, endDate)

    override suspend fun getExpenseById(id: String): Expense? = withContext(dispatchers.io) {
        expenseDao.getById(id)?.toDomain()
    }

    override suspend fun saveManualExpense(expense: Expense): AppResult<Expense> =
        withContext(dispatchers.io) {
            try {
                if (expense.sourceType == ExpenseSourceType.SERVICE_RECORD || expense.sourceType == ExpenseSourceType.FUEL_LOG) {
                    return@withContext AppResult.Error(
                        AppError.Validation("sourceType", "Pengeluaran dari servis atau BBM dikelola otomatis oleh fitur asalnya.")
                    )
                }
                expenseDao.upsert(expense.toEntity())
                AppResult.Success(expense)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menyimpan pengeluaran", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun deleteManualExpense(expenseId: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                val existing = expenseDao.getById(expenseId)
                    ?: return@withContext AppResult.Error(AppError.NotFound("Pengeluaran", expenseId))
                if (existing.sourceType == ExpenseSourceType.SERVICE_RECORD || existing.sourceType == ExpenseSourceType.FUEL_LOG) {
                    return@withContext AppResult.Error(
                        AppError.Validation("sourceType", "Pengeluaran dari servis atau BBM hanya dapat dihapus lewat fitur asalnya.")
                    )
                }
                expenseDao.deleteById(expenseId)
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menghapus pengeluaran", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun saveCustomCategory(category: ExpenseCategory): AppResult<ExpenseCategory> =
        withContext(dispatchers.io) {
            try {
                val saved = transactionRunner.runInTransaction {
                    val existing = expenseCategoryDao.getById(category.id)
                    val sortOrder = existing?.sortOrder ?: (expenseCategoryDao.getMaxSortOrder() + 1)
                    val entity = category.copy(
                        isSystemDefault = existing?.isSystemDefault ?: false,
                        code = existing?.code,
                        sortOrder = sortOrder
                    ).toEntity()
                    expenseCategoryDao.upsert(entity)
                    entity.toDomain()
                }
                AppResult.Success(saved)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menyimpan kategori pengeluaran", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun setCategoryArchived(categoryId: String, archived: Boolean): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                expenseCategoryDao.setArchived(categoryId, archived)
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal mengubah status arsip kategori", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun deleteOrArchiveCustomCategory(categoryId: String): AppResult<Boolean> =
        withContext(dispatchers.io) {
            try {
                val deletedPermanently = transactionRunner.runInTransaction {
                    val existing = expenseCategoryDao.getById(categoryId)
                        ?: throw IllegalArgumentException("Kategori tidak ditemukan.")
                    if (existing.isSystemDefault) {
                        // Kategori bawaan hanya boleh diarsipkan, tidak pernah dihapus permanen
                        expenseCategoryDao.setArchived(categoryId, true)
                        return@runInTransaction false
                    }
                    val usageCount = expenseDao.countByCategoryId(categoryId)
                    if (usageCount > 0) {
                        // Terlindung ON DELETE RESTRICT -> arahkan ke soft-archive agar histori utuh
                        expenseCategoryDao.setArchived(categoryId, true)
                        false
                    } else {
                        expenseCategoryDao.deleteCustomById(categoryId)
                        true
                    }
                }
                AppResult.Success(deletedPermanently)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menghapus/mengarsipkan kategori", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    companion object {
        private const val TAG = "ExpenseRepositoryImpl"
    }
}
