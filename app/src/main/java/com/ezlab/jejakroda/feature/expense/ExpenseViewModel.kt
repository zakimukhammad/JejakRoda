package com.ezlab.jejakroda.feature.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.userMessage
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.ExpenseCategory
import com.ezlab.jejakroda.domain.model.ExpenseFilter
import com.ezlab.jejakroda.domain.model.ExpenseItemDetails
import com.ezlab.jejakroda.domain.model.ExpensePeriodFilter
import com.ezlab.jejakroda.domain.model.ExpenseSummary
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.expense.ArchiveOrDeleteExpenseCategoryUseCase
import com.ezlab.jejakroda.domain.usecase.expense.DeleteExpenseUseCase
import com.ezlab.jejakroda.domain.usecase.expense.ObserveExpenseCategoriesUseCase
import com.ezlab.jejakroda.domain.usecase.expense.ObserveExpenseSummaryUseCase
import com.ezlab.jejakroda.domain.usecase.expense.SaveExpenseCategoryUseCase
import com.ezlab.jejakroda.domain.usecase.expense.SaveExpenseUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehiclesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ExpenseUiState(
    val isLoading: Boolean = true,
    val lockedVehicleId: String? = null,
    val filter: ExpenseFilter = ExpenseFilter(),
    val vehicles: List<Vehicle> = emptyList(),
    val activeCategories: List<ExpenseCategory> = emptyList(),
    val allCategories: List<ExpenseCategory> = emptyList(),
    val items: List<ExpenseItemDetails> = emptyList(),
    val summary: ExpenseSummary = ExpenseSummary(),
    val currencyCode: CurrencyCode = CurrencyCode.IDR,
    val today: LocalDate = LocalDate.now()
)

sealed interface ExpenseUiEffect {
    data class ShowMessage(val message: String) : ExpenseUiEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseViewModel(
    private val initialVehicleId: String?,
    observeVehiclesUseCase: ObserveVehiclesUseCase,
    observeExpenseCategoriesUseCase: ObserveExpenseCategoriesUseCase,
    private val observeExpenseSummaryUseCase: ObserveExpenseSummaryUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val saveExpenseUseCase: SaveExpenseUseCase,
    private val deleteExpenseUseCase: DeleteExpenseUseCase,
    private val saveExpenseCategoryUseCase: SaveExpenseCategoryUseCase,
    private val archiveOrDeleteExpenseCategoryUseCase: ArchiveOrDeleteExpenseCategoryUseCase,
    private val dateTimeProvider: DateTimeProvider
) : ViewModel() {

    private val filterFlow = MutableStateFlow(ExpenseFilter(vehicleId = initialVehicleId))
    private val _effects = Channel<ExpenseUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val dashboardFlow = filterFlow.flatMapLatest { filter ->
        observeExpenseSummaryUseCase(filter)
    }

    val uiState: StateFlow<ExpenseUiState> = combine(
        filterFlow,
        observeVehiclesUseCase(includeArchived = false),
        observeExpenseCategoriesUseCase(includeArchived = true),
        dashboardFlow,
        observeAppPreferencesUseCase()
    ) { filter, vehicles, allCategories, data, prefs ->
        ExpenseUiState(
            isLoading = false,
            lockedVehicleId = initialVehicleId,
            filter = filter,
            vehicles = vehicles,
            activeCategories = allCategories.filter { !it.isArchived },
            allCategories = allCategories,
            items = data.items,
            summary = data.summary,
            currencyCode = prefs.currencyCode,
            today = dateTimeProvider.today()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpenseUiState(
            lockedVehicleId = initialVehicleId,
            filter = ExpenseFilter(vehicleId = initialVehicleId),
            today = dateTimeProvider.today()
        )
    )

    fun onPeriodSelected(period: ExpensePeriodFilter) {
        filterFlow.update { it.copy(period = period) }
    }

    fun onVehicleSelected(vehicleId: String?) {
        if (initialVehicleId != null) return
        filterFlow.update { it.copy(vehicleId = vehicleId) }
    }

    fun onCategorySelected(categoryId: String?) {
        filterFlow.update {
            it.copy(categoryId = if (it.categoryId == categoryId) null else categoryId)
        }
    }

    fun onSaveExpense(
        existingId: String?,
        vehicleId: String,
        categoryId: String,
        title: String,
        amount: Double,
        expenseDate: LocalDate,
        notes: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            when (val res = saveExpenseUseCase(
                existingId = existingId,
                vehicleId = vehicleId,
                categoryId = categoryId,
                title = title,
                amount = amount,
                expenseDate = expenseDate,
                notes = notes
            )) {
                is AppResult.Success -> {
                    onSuccess()
                    _effects.send(
                        ExpenseUiEffect.ShowMessage(
                            if (existingId == null) "Pengeluaran berhasil dicatat." else "Pengeluaran berhasil diperbarui."
                        )
                    )
                }
                is AppResult.Error -> _effects.send(ExpenseUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }

    fun onDeleteExpense(expenseId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = deleteExpenseUseCase(expenseId)) {
                is AppResult.Success -> {
                    onSuccess()
                    _effects.send(ExpenseUiEffect.ShowMessage("Pengeluaran dihapus."))
                }
                is AppResult.Error -> _effects.send(ExpenseUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }

    fun onSaveCustomCategory(
        existingId: String?,
        name: String,
        colorHex: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            when (val res = saveExpenseCategoryUseCase(existingId, name, colorHex)) {
                is AppResult.Success -> {
                    onSuccess()
                    _effects.send(ExpenseUiEffect.ShowMessage("Kategori \"${res.data.name}\" disimpan."))
                }
                is AppResult.Error -> _effects.send(ExpenseUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }

    fun onDeleteOrArchiveCategory(category: ExpenseCategory) {
        viewModelScope.launch {
            when (val res = archiveOrDeleteExpenseCategoryUseCase(category.id)) {
                is AppResult.Success -> {
                    val msg = if (res.data) {
                        "Kategori \"${category.name}\" dihapus permanen."
                    } else {
                        "Kategori \"${category.name}\" diarsipkan agar riwayat transaksi tetap utuh."
                    }
                    _effects.send(ExpenseUiEffect.ShowMessage(msg))
                }
                is AppResult.Error -> _effects.send(ExpenseUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }

    fun onRestoreCategory(category: ExpenseCategory) {
        viewModelScope.launch {
            when (val res = archiveOrDeleteExpenseCategoryUseCase.setArchived(category.id, false)) {
                is AppResult.Success -> _effects.send(
                    ExpenseUiEffect.ShowMessage("Kategori \"${category.name}\" diaktifkan kembali.")
                )
                is AppResult.Error -> _effects.send(ExpenseUiEffect.ShowMessage(res.error.userMessage()))
            }
        }
    }
}
