package com.ezlab.jejakroda.feature.expense

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDangerDialog
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaHeroCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaLoadingSkeleton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaNumberField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaSecondaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextField
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.CategoryExpenseBreakdown
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.Expense
import com.ezlab.jejakroda.domain.model.ExpenseCategory
import com.ezlab.jejakroda.domain.model.ExpenseItemDetails
import com.ezlab.jejakroda.domain.model.ExpensePeriodFilter
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import com.ezlab.jejakroda.domain.model.Vehicle
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.roundToInt

private val CustomCategorySwatches = listOf(
    "#0F172A",
    "#84CC16",
    "#2563EB",
    "#7C3AED",
    "#EA580C",
    "#0D9488",
    "#DB2777",
    "#D97706"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseScreen(
    initialVehicleId: String? = null,
    openCategoryManagerInitially: Boolean = false,
    showTopBar: Boolean = true,
    onBackClick: () -> Unit = {},
    onOpenServiceDetail: (String) -> Unit,
    onOpenFuelLog: (String) -> Unit = {},
    onAddVehicleClick: () -> Unit = {},
    viewModel: ExpenseViewModel = koinViewModel(parameters = { parametersOf(initialVehicleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showExpenseForm by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var deleteTarget by remember { mutableStateOf<ExpenseItemDetails?>(null) }
    var showCategoryManager by remember { mutableStateOf(openCategoryManagerInitially) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ExpenseUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    if (showExpenseForm) {
        ExpenseFormDialog(
            editing = editingExpense,
            vehicles = uiState.vehicles,
            categories = uiState.activeCategories,
            lockedVehicleId = uiState.lockedVehicleId ?: uiState.filter.vehicleId,
            today = uiState.today,
            onDismiss = {
                showExpenseForm = false
                editingExpense = null
            },
            onSave = { vehicleId, categoryId, title, amount, date, notes ->
                viewModel.onSaveExpense(
                    existingId = editingExpense?.id,
                    vehicleId = vehicleId,
                    categoryId = categoryId,
                    title = title,
                    amount = amount,
                    expenseDate = date,
                    notes = notes
                ) {
                    showExpenseForm = false
                    editingExpense = null
                }
            },
            onRequestDelete = editingExpense?.let { exp ->
                {
                    showExpenseForm = false
                    deleteTarget = uiState.items.firstOrNull { it.expense.id == exp.id }
                    editingExpense = null
                }
            }
        )
    }

    deleteTarget?.let { target ->
        JejakRodaDangerDialog(
            title = "Hapus Pengeluaran?",
            message = "Catat pengeluaran \"${target.expense.title}\" sebesar ${Formatters.formatCurrency(target.expense.amount, uiState.currencyCode)} akan dihapus permanen.",
            confirmText = "Hapus",
            onConfirm = {
                viewModel.onDeleteExpense(target.expense.id) {
                    deleteTarget = null
                }
            },
            onDismiss = { deleteTarget = null }
        )
    }

    if (showCategoryManager) {
        ExpenseCategoryManagerDialog(
            categories = uiState.allCategories,
            onDismiss = { showCategoryManager = false },
            onAddCategory = { name, colorHex, onDone ->
                viewModel.onSaveCustomCategory(null, name, colorHex, onDone)
            },
            onDeleteOrArchive = viewModel::onDeleteOrArchiveCategory,
            onRestore = viewModel::onRestoreCategory
        )
    }

    val openNewExpense: () -> Unit = {
        if (uiState.vehicles.isEmpty()) {
            onAddVehicleClick()
        } else {
            editingExpense = null
            showExpenseForm = true
        }
    }

    val bodyContent: @Composable (Modifier) -> Unit = { contentModifier ->
        Column(modifier = contentModifier.fillMaxSize()) {
            // Filter Periode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = JejakRodaTheme.spacing.md, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpensePeriodFilter.entries.forEach { period ->
                    FilterChip(
                        selected = uiState.filter.period == period,
                        onClick = { viewModel.onPeriodSelected(period) },
                        label = { Text(period.displayLabel()) }
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = { showCategoryManager = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Category,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Kategori") }
                )
            }

            // Filter Kendaraan (hanya jika tidak dikunci ke 1 kendaraan & punya >1 kendaraan)
            if (uiState.lockedVehicleId == null && uiState.vehicles.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = JejakRodaTheme.spacing.md, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.filter.vehicleId == null,
                        onClick = { viewModel.onVehicleSelected(null) },
                        label = { Text("Semua Kendaraan") }
                    )
                    uiState.vehicles.forEach { v ->
                        FilterChip(
                            selected = uiState.filter.vehicleId == v.id,
                            onClick = { viewModel.onVehicleSelected(v.id) },
                            label = { Text(v.name) }
                        )
                    }
                }
            }

            // Filter Kategori aktif (jika kategori dipilih, tampilkan chip reset cepat)
            if (uiState.filter.categoryId != null) {
                val activeCat = uiState.allCategories.firstOrNull { it.id == uiState.filter.categoryId }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = JejakRodaTheme.spacing.md, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = true,
                        onClick = { viewModel.onCategorySelected(null) },
                        label = { Text("Kategori: ${activeCat?.name ?: "Terpilih"} (Ketuk untuk reset)") }
                    )
                }
            }

            when {
                uiState.isLoading -> JejakRodaLoadingSkeleton()
                uiState.vehicles.isEmpty() -> JejakRodaEmptyState(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Belum Ada Kendaraan",
                    description = "Tambahkan kendaraan terlebih dahulu untuk mulai mencatat dan memantau pengeluaran perawatan.",
                    actionText = "Tambah Kendaraan",
                    onActionClick = onAddVehicleClick,
                    modifier = Modifier.weight(1f)
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = JejakRodaTheme.spacing.md,
                            end = JejakRodaTheme.spacing.md,
                            top = 6.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.sm)
                    ) {
                        // Kartu Ringkasan Hero
                        item(key = "expense-summary-hero") {
                            JejakRodaHeroCard {
                                Text(
                                    text = "Total Pengeluaran (${uiState.filter.period.displayLabel()})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.78f)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = Formatters.formatCurrency(
                                        uiState.summary.filteredTotal,
                                        uiState.currencyCode
                                    ),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = JejakRodaTheme.colors.brandAccent
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Bulan Ini",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.7f)
                                        )
                                        Text(
                                            text = Formatters.formatCurrency(
                                                uiState.summary.thisMonthTotal,
                                                uiState.currencyCode
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = JejakRodaTheme.colors.onHeroContainer
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Tahun Ini",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.7f)
                                        )
                                        Text(
                                            text = Formatters.formatCurrency(
                                                uiState.summary.thisYearTotal,
                                                uiState.currencyCode
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = JejakRodaTheme.colors.onHeroContainer
                                        )
                                    }
                                }
                            }
                        }

                        // Grafik Distribusi Kategori (Compose Canvas)
                        if (uiState.summary.byCategory.isNotEmpty()) {
                            item(key = "expense-category-chart") {
                                ExpenseCategoryBreakdownCard(
                                    breakdown = uiState.summary.byCategory,
                                    currencyCode = uiState.currencyCode,
                                    selectedCategoryId = uiState.filter.categoryId,
                                    onCategoryClick = { viewModel.onCategorySelected(it) }
                                )
                            }
                        }

                        if (uiState.items.isEmpty()) {
                            item(key = "expense-empty") {
                                JejakRodaEmptyState(
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    title = "Belum Ada Pengeluaran",
                                    description = "Catat pengeluaran seperti BBM, pajak, asuransi, atau parkir. Biaya dari riwayat servis otomatis masuk di sini tanpa pencatatan ganda.",
                                    actionText = "Catat Pengeluaran",
                                    onActionClick = openNewExpense
                                )
                            }
                        } else {
                            item(key = "expense-list-header") {
                                Text(
                                    text = "Daftar Transaksi (${uiState.items.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(uiState.items, key = { it.expense.id }) { item ->
                                ExpenseTransactionCard(
                                    item = item,
                                    currencyCode = uiState.currencyCode,
                                    showVehicleName = uiState.lockedVehicleId == null && uiState.filter.vehicleId == null,
                                    onClick = {
                                        when {
                                            item.expense.sourceType == ExpenseSourceType.SERVICE_RECORD && item.expense.serviceRecordId != null ->
                                                onOpenServiceDetail(item.expense.serviceRecordId)
                                            item.expense.sourceType == ExpenseSourceType.FUEL_LOG ->
                                                onOpenFuelLog(item.expense.vehicleId)
                                            else -> {
                                                editingExpense = item.expense
                                                showExpenseForm = true
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTopBar) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Pengeluaran",
                            style = MaterialTheme.typography.headlineMedium
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showCategoryManager = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Category,
                                contentDescription = "Kelola Kategori"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            floatingActionButton = {
                if (uiState.vehicles.isNotEmpty()) {
                    FloatingActionButton(
                        onClick = openNewExpense,
                        containerColor = JejakRodaTheme.colors.brandAccent,
                        contentColor = JejakRodaTheme.colors.onBrandAccent
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = "Tambah Pengeluaran")
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            bodyContent(Modifier.padding(padding))
        }
    } else {
        Scaffold(
            floatingActionButton = {
                if (uiState.vehicles.isNotEmpty()) {
                    FloatingActionButton(
                        onClick = openNewExpense,
                        containerColor = JejakRodaTheme.colors.brandAccent,
                        contentColor = JejakRodaTheme.colors.onBrandAccent
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = "Tambah Pengeluaran")
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            bodyContent(Modifier.padding(padding))
        }
    }
}

@Composable
private fun ExpenseCategoryBreakdownCard(
    breakdown: List<CategoryExpenseBreakdown>,
    currencyCode: CurrencyCode,
    selectedCategoryId: String?,
    onCategoryClick: (String) -> Unit
) {
    JejakRodaCard {
        Text(
            text = "Distribusi per Kategori",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Grafik Batang Proporsional (Compose Canvas)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            val totalWidth = size.width
            var startX = 0f
            breakdown.forEachIndexed { index, item ->
                val segWidth = if (index == breakdown.lastIndex) {
                    (totalWidth - startX).coerceAtLeast(0f)
                } else {
                    (totalWidth * item.percentage).coerceAtLeast(4f)
                }
                drawRoundRect(
                    color = parseHexColor(item.category.colorHex),
                    topLeft = Offset(startX, 0f),
                    size = Size(segWidth, size.height),
                    cornerRadius = CornerRadius(0f, 0f)
                )
                startX += segWidth
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            breakdown.forEach { entry ->
                val isSelected = selectedCategoryId == entry.category.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) JejakRodaTheme.colors.brandAccentSubtle else Color.Transparent
                        )
                        .clickable { onCategoryClick(entry.category.id) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(entry.category.colorHex))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = entry.category.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${(entry.percentage * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = JejakRodaTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = Formatters.formatCurrency(entry.totalAmount, currencyCode),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpenseTransactionCard(
    item: ExpenseItemDetails,
    currencyCode: CurrencyCode,
    showVehicleName: Boolean,
    onClick: () -> Unit
) {
    val isFromService = item.expense.sourceType == ExpenseSourceType.SERVICE_RECORD
    val isFromFuel = item.expense.sourceType == ExpenseSourceType.FUEL_LOG
    val catColor = parseHexColor(item.category.colorHex)

    JejakRodaCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(catColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFromService) Icons.Rounded.Build else Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = catColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.expense.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(item.category.name)
                        append(" • ")
                        append(Formatters.formatShortDate(item.expense.expenseDate))
                        if (showVehicleName) {
                            append(" • ")
                            append(item.vehicleName)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isFromService || isFromFuel) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(JejakRodaTheme.colors.statusInfoContainer)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isFromService) {
                                "Dari Servis • Ketuk untuk buka detail"
                            } else {
                                "Dari Catatan BBM • Ketuk untuk buka BBM"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = JejakRodaTheme.colors.statusInfo
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = Formatters.formatCurrency(item.expense.amount, currencyCode),
                style = MaterialTheme.typography.titleSmall,
                color = JejakRodaTheme.colors.textPrimary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseFormDialog(
    editing: Expense?,
    vehicles: List<Vehicle>,
    categories: List<ExpenseCategory>,
    lockedVehicleId: String?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double, LocalDate, String?) -> Unit,
    onRequestDelete: (() -> Unit)?
) {
    var selectedVehicleId by remember {
        mutableStateOf(editing?.vehicleId ?: lockedVehicleId ?: vehicles.firstOrNull()?.id.orEmpty())
    }
    var selectedCategoryId by remember {
        mutableStateOf(editing?.categoryId ?: categories.firstOrNull()?.id.orEmpty())
    }
    var title by remember { mutableStateOf(editing?.title.orEmpty()) }
    var amountText by remember {
        mutableStateOf(editing?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty())
    }
    var expenseDate by remember { mutableStateOf(editing?.expenseDate ?: today) }
    var notes by remember { mutableStateOf(editing?.notes.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = expenseDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                JejakRodaTextButton(
                    text = "Pilih",
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            expenseDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                )
            },
            dismissButton = {
                JejakRodaTextButton(text = "Batal", onClick = { showDatePicker = false })
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (editing == null) "Catat Pengeluaran" else "Edit Pengeluaran",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (vehicles.size > 1 && lockedVehicleId == null) {
                    val selectedVehicle = vehicles.firstOrNull { it.id == selectedVehicleId }
                    JejakRodaDropdownField(
                        label = "Kendaraan",
                        selectedText = selectedVehicle?.name ?: "Pilih kendaraan",
                        options = vehicles,
                        optionLabel = { it.name },
                        onOptionSelected = { selectedVehicleId = it.id }
                    )
                }

                val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
                JejakRodaDropdownField(
                    label = "Kategori",
                    selectedText = selectedCategory?.name ?: "Pilih kategori",
                    options = categories,
                    optionLabel = { it.name },
                    onOptionSelected = { selectedCategoryId = it.id }
                )

                JejakRodaTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Judul Pengeluaran",
                    placeholder = "Mis. Isi Pertamax / Bayar Pajak Tahunan"
                )

                JejakRodaNumberField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "Nominal Biaya",
                    allowDecimal = false
                )

                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, JejakRodaTheme.colors.borderStrong)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Tanggal Transaksi",
                                style = MaterialTheme.typography.labelSmall,
                                color = JejakRodaTheme.colors.textSecondary
                            )
                            Text(
                                text = Formatters.formatShortDate(expenseDate),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Pilih Tanggal",
                            tint = JejakRodaTheme.colors.textSecondary
                        )
                    }
                }

                JejakRodaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Catatan (Opsional)",
                    singleLine = false,
                    maxLines = 3
                )

                if (onRequestDelete != null) {
                    JejakRodaTextButton(
                        text = "Hapus Pengeluaran Ini",
                        onClick = onRequestDelete,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            JejakRodaPrimaryButton(
                text = "Simpan",
                onClick = {
                    val amount = amountText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    onSave(selectedVehicleId, selectedCategoryId, title, amount, expenseDate, notes)
                }
            )
        },
        dismissButton = {
            JejakRodaTextButton(text = "Batal", onClick = onDismiss)
        }
    )
}

@Composable
private fun ExpenseCategoryManagerDialog(
    categories: List<ExpenseCategory>,
    onDismiss: () -> Unit,
    onAddCategory: (String, String, () -> Unit) -> Unit,
    onDeleteOrArchive: (ExpenseCategory) -> Unit,
    onRestore: (ExpenseCategory) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(CustomCategorySwatches[1]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Kelola Kategori Pengeluaran",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                JejakRodaTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = "Nama Kategori Baru",
                    placeholder = "Mis. Parkir & Tol, Cuci Kendaraan"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomCategorySwatches.forEach { hex ->
                        val isSelected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(
                                    width = if (isSelected) 2.5.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                JejakRodaSecondaryButton(
                    text = "Tambah Kategori Kustom",
                    onClick = {
                        onAddCategory(newName, selectedColor) { newName = "" }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = JejakRodaTheme.colors.borderSubtle)

                categories.forEach { cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(cat.colorHex))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (cat.isArchived) JejakRodaTheme.colors.textMuted else JejakRodaTheme.colors.textPrimary
                            )
                            Text(
                                text = buildString {
                                    append(if (cat.isSystemDefault) "Bawaan" else "Kustom")
                                    if (cat.isArchived) append(" • Diarsipkan")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = JejakRodaTheme.colors.textSecondary
                            )
                        }
                        if (cat.isArchived) {
                            IconButton(onClick = { onRestore(cat) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = "Aktifkan kembali"
                                )
                            }
                        } else if (!cat.isSystemDefault) {
                            IconButton(onClick = { onDeleteOrArchive(cat) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus atau arsipkan",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            JejakRodaTextButton(text = "Selesai", onClick = onDismiss)
        }
    )
}

fun ExpensePeriodFilter.displayLabel(): String = when (this) {
    ExpensePeriodFilter.THIS_MONTH -> "Bulan Ini"
    ExpensePeriodFilter.LAST_3_MONTHS -> "3 Bulan"
    ExpensePeriodFilter.THIS_YEAR -> "Tahun Ini"
    ExpensePeriodFilter.ALL -> "Semua"
}

private fun parseHexColor(hex: String): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(Color(0xFF64748B))
}
