package com.ezlab.jejakroda.domain.usecase.expense

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.Expense
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import com.ezlab.jejakroda.domain.repository.ExpenseRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExpenseDeduplicationAndUseCasesTest {

    private val repository = mockk<ExpenseRepository>()
    private val dateTimeProvider = mockk<DateTimeProvider>().apply {
        every { nowMillis() } returns 1_800_000_000_000L
        every { today() } returns LocalDate.of(2026, 12, 26)
    }

    private val saveExpenseUseCase = SaveExpenseUseCase(repository, dateTimeProvider)
    private val deleteExpenseUseCase = DeleteExpenseUseCase(repository)

    @Test
    fun editingServiceGeneratedExpenseIsRejectedToPreventDuplication() = runTest {
        val serviceExpense = Expense(
            id = "exp-srv-1",
            vehicleId = "v1",
            categoryId = "cat-routine",
            sourceType = ExpenseSourceType.SERVICE_RECORD,
            serviceRecordId = "srv-1",
            title = "Ganti Oli",
            amount = 350_000.0,
            expenseDate = LocalDate.of(2026, 12, 20)
        )
        coEvery { repository.getExpenseById("exp-srv-1") } returns serviceExpense

        val result = saveExpenseUseCase(
            existingId = "exp-srv-1",
            vehicleId = "v1",
            categoryId = "cat-routine",
            title = "Ganti Oli Edited",
            amount = 400_000.0,
            expenseDate = LocalDate.of(2026, 12, 20),
            notes = null
        )

        assertTrue(result is AppResult.Error && result.error is AppError.Validation)
        coVerify(exactly = 0) { repository.saveManualExpense(any()) }
    }

    @Test
    fun deletingServiceGeneratedExpenseIsRejected() = runTest {
        val serviceExpense = Expense(
            id = "exp-srv-1",
            vehicleId = "v1",
            categoryId = "cat-routine",
            sourceType = ExpenseSourceType.SERVICE_RECORD,
            serviceRecordId = "srv-1",
            title = "Ganti Oli",
            amount = 350_000.0,
            expenseDate = LocalDate.of(2026, 12, 20)
        )
        coEvery { repository.getExpenseById("exp-srv-1") } returns serviceExpense

        val result = deleteExpenseUseCase("exp-srv-1")

        assertTrue(result is AppResult.Error && result.error is AppError.Validation)
        coVerify(exactly = 0) { repository.deleteManualExpense(any()) }
    }

    @Test
    fun savingValidManualExpenseSucceeds() = runTest {
        coEvery { repository.saveManualExpense(any()) } answers { AppResult.Success(firstArg()) }

        val result = saveExpenseUseCase(
            existingId = null,
            vehicleId = "v1",
            categoryId = "cat-fuel",
            title = "Isi Pertamax",
            amount = 150_000.0,
            expenseDate = LocalDate.of(2026, 12, 26),
            notes = "Full tank"
        )

        assertTrue(result is AppResult.Success)
        coVerify(exactly = 1) { repository.saveManualExpense(any()) }
    }

    @Test
    fun savingZeroOrNegativeAmountIsRejected() = runTest {
        val result = saveExpenseUseCase(
            existingId = null,
            vehicleId = "v1",
            categoryId = "cat-fuel",
            title = "Parkir",
            amount = 0.0,
            expenseDate = LocalDate.of(2026, 12, 26),
            notes = null
        )

        assertTrue(result is AppResult.Error && result.error is AppError.Validation)
    }
}
