package com.ezlab.jejakroda.feature.fuel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDangerDialog
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaHeroCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaInlineBanner
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaLoadingSkeleton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaNumberField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextField
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.FuelLog
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleType
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

private val CommonFuelTypes = listOf(
    "Pertamax",
    "Pertalite",
    "Pertamax Turbo",
    "Pertamax Green 95",
    "Solar / Biosolar",
    "Pertamina Dex / Dexlite",
    "Shell Super",
    "Shell V-Power",
    "BP 92 / Ultimate",
    "Lainnya"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelLogScreen(
    vehicleId: String,
    onBackClick: () -> Unit,
    viewModel: FuelLogViewModel = koinViewModel(parameters = { parametersOf(vehicleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<FuelLog?>(null) }
    var deleteTarget by remember { mutableStateOf<FuelLog?>(null) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is FuelLogUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    val vehicle = uiState.vehicle

    if (showFormDialog && vehicle != null && vehicle.vehicleType != VehicleType.BICYCLE) {
        FuelLogFormDialog(
            editing = editingLog,
            vehicle = vehicle,
            today = uiState.today,
            onDismiss = {
                showFormDialog = false
                editingLog = null
            },
            onSave = { refuelDate, odoKm, liters, pricePerLiter, totalCost, fuelType, isFull, isMissed, syncOdo, recExp, notes ->
                viewModel.onSaveFuelLog(
                    existingId = editingLog?.id,
                    refuelDate = refuelDate,
                    odometerKm = odoKm,
                    volumeLiters = liters,
                    pricePerLiter = pricePerLiter,
                    totalCost = totalCost,
                    fuelType = fuelType,
                    isFullTank = isFull,
                    isMissedPrevious = isMissed,
                    syncOdometer = syncOdo,
                    recordExpense = recExp,
                    notes = notes
                ) {
                    showFormDialog = false
                    editingLog = null
                }
            },
            onRequestDelete = editingLog?.let { log ->
                {
                    showFormDialog = false
                    deleteTarget = log
                    editingLog = null
                }
            }
        )
    }

    deleteTarget?.let { target ->
        JejakRodaDangerDialog(
            title = "Hapus Catatan BBM?",
            message = "Pengisian ${target.fuelType} (${String.format(Locale("id", "ID"), "%.2f", target.volumeLiters)} L) akan dihapus beserta pengeluaran BBM terkait, dan efisiensi baris sesudahnya akan dihitung ulang.",
            confirmText = "Hapus",
            onConfirm = {
                viewModel.onDeleteFuelLog(target.id) { deleteTarget = null }
            },
            onDismiss = { deleteTarget = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Konsumsi BBM",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        if (vehicle != null) {
                            Text(
                                text = vehicle.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = JejakRodaTheme.colors.textSecondary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (vehicle != null && vehicle.vehicleType != VehicleType.BICYCLE) {
                FloatingActionButton(
                    onClick = {
                        editingLog = null
                        showFormDialog = true
                    },
                    containerColor = JejakRodaTheme.colors.brandAccent,
                    contentColor = JejakRodaTheme.colors.onBrandAccent
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "Catat BBM")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            uiState.isLoading -> JejakRodaLoadingSkeleton(modifier = Modifier.padding(padding))
            vehicle?.vehicleType == VehicleType.BICYCLE -> JejakRodaEmptyState(
                icon = Icons.Rounded.LocalGasStation,
                title = "Khusus Kendaraan Bermotor",
                description = "Fitur pencatatan konsumsi BBM tidak berlaku untuk kendaraan jenis Sepeda.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
            uiState.logsDesc.isEmpty() -> JejakRodaEmptyState(
                icon = Icons.Rounded.LocalGasStation,
                title = "Belum Ada Catatan BBM",
                description = "Catat pengisian BBM secara rutin (isi penuh untuk akurasi metode Full-to-Full) untuk menghitung konsumsi km/L dan biaya per kilometer.",
                actionText = "Catat Pengisian BBM",
                onActionClick = {
                    editingLog = null
                    showFormDialog = true
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
            else -> {
                val chartPoints = remember(uiState.logsDesc) {
                    uiState.logsDesc.asReversed().mapNotNull { it.calculatedKmPerLiter }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(
                        start = JejakRodaTheme.spacing.md,
                        end = JejakRodaTheme.spacing.md,
                        top = 6.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.sm)
                ) {
                    // Hero Ringkasan Efisiensi BBM
                    item(key = "fuel-hero") {
                        JejakRodaHeroCard {
                            Text(
                                text = "Rata-Rata Konsumsi BBM (Distance-Weighted)",
                                style = MaterialTheme.typography.labelMedium,
                                color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.78f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = uiState.summary.averageKmPerLiter?.let {
                                    "${String.format(Locale("id", "ID"), "%.2f", it)} km/L"
                                } ?: "Menunggu 2x Isi Penuh",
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
                                        text = "Biaya per KM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.7f)
                                    )
                                    Text(
                                        text = uiState.summary.averageCostPerKm?.let {
                                            "${Formatters.formatCurrency(it, uiState.currencyCode)}/km"
                                        } ?: "-",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = JejakRodaTheme.colors.onHeroContainer
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Total (${String.format(Locale("id", "ID"), "%.1f", uiState.summary.totalLiters)} L)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.7f)
                                    )
                                    Text(
                                        text = Formatters.formatCurrency(uiState.summary.totalCost, uiState.currencyCode),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = JejakRodaTheme.colors.onHeroContainer
                                    )
                                }
                            }
                        }
                    }

                    // Grafik Tren Konsumsi BBM (Compose Canvas)
                    if (chartPoints.size >= 2) {
                        item(key = "fuel-trend-chart") {
                            FuelEfficiencyTrendCard(points = chartPoints)
                        }
                    }

                    // Penjelasan Transparan Metode Full-to-Full
                    item(key = "fuel-method-banner") {
                        JejakRodaInlineBanner(
                            message = "Konsumsi km/L dihitung memakai metode Full-to-Full Cumulative. Pengisian tidak penuh (parsial) diakumulasi hingga isi penuh berikutnya, dan pengisian terlewat otomatis memutus segmen agar rata-rata tetap akurat."
                        )
                    }

                    item(key = "fuel-history-header") {
                        Text(
                            text = "Histori Pengisian (${uiState.logsDesc.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(uiState.logsDesc, key = { it.id }) { log ->
                        FuelLogItemCard(
                            log = log,
                            distanceUnit = uiState.distanceUnit,
                            currencyCode = uiState.currencyCode,
                            onClick = {
                                editingLog = log
                                showFormDialog = true
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FuelEfficiencyTrendCard(points: List<Double>) {
    val lineColor = JejakRodaTheme.colors.brandAccent
    val gridColor = JejakRodaTheme.colors.borderSubtle
    val minVal = points.minOrNull() ?: 0.0
    val maxVal = points.maxOrNull() ?: 1.0
    val range = (maxVal - minVal).takeIf { it > 0.1 } ?: 1.0

    JejakRodaCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tren Efisiensi (km/L)",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Min ${String.format(Locale("id", "ID"), "%.1f", minVal)} • Maks ${String.format(Locale("id", "ID"), "%.1f", maxVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = JejakRodaTheme.colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val padX = 12.dp.toPx()
            val padY = 12.dp.toPx()
            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
            val usableH = (size.height - padY * 2).coerceAtLeast(1f)

            // Garis bantu horizontal
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = padY + usableH * frac
                drawLine(
                    color = gridColor,
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val stepX = usableW / (points.size - 1).coerceAtLeast(1)
            val path = Path()
            val coords = points.mapIndexed { idx, value ->
                val x = padX + idx * stepX
                val normY = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
                val y = padY + usableH * (1f - normY)
                Offset(x, y)
            }
            coords.forEachIndexed { idx, pt ->
                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            coords.forEach { pt ->
                drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pt)
            }
        }
    }
}

@Composable
private fun FuelLogItemCard(
    log: FuelLog,
    distanceUnit: DistanceUnit,
    currencyCode: CurrencyCode,
    onClick: () -> Unit
) {
    JejakRodaCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${log.fuelType} • ${String.format(Locale("id", "ID"), "%.2f", log.volumeLiters)} L",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${Formatters.formatShortDate(log.refuelDate)} • ${Formatters.formatDistance(log.odometerKm, distanceUnit)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatCurrency(log.totalCost, currencyCode),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${Formatters.formatCurrency(log.pricePerLiter, currencyCode)}/L",
                    style = MaterialTheme.typography.labelSmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            log.calculatedKmPerLiter != null -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(JejakRodaTheme.colors.brandAccentSubtle)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${String.format(Locale("id", "ID"), "%.2f", log.calculatedKmPerLiter)} km/L",
                            style = MaterialTheme.typography.labelSmall,
                            color = JejakRodaTheme.colors.onBrandAccentSubtle
                        )
                    }
                    log.calculatedCostPerKm?.let { cpk ->
                        Text(
                            text = "${Formatters.formatCurrency(cpk, currencyCode)}/km",
                            style = MaterialTheme.typography.labelSmall,
                            color = JejakRodaTheme.colors.textSecondary
                        )
                    }
                }
            }
            log.isMissedPrevious -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(JejakRodaTheme.colors.statusApproachingContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Segmen terputus (pengisian sebelumnya tidak dicatat)",
                        style = MaterialTheme.typography.labelSmall,
                        color = JejakRodaTheme.colors.statusApproaching
                    )
                }
            }
            !log.isFullTank -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(JejakRodaTheme.colors.statusInfoContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Parsial — dihitung saat isi penuh berikutnya",
                        style = MaterialTheme.typography.labelSmall,
                        color = JejakRodaTheme.colors.statusInfo
                    )
                }
            }
            else -> {
                Text(
                    text = "Titik awal jangkar Full-to-Full",
                    style = MaterialTheme.typography.labelSmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FuelLogFormDialog(
    editing: FuelLog?,
    vehicle: Vehicle,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (LocalDate, Double, Double, Double, Double, String, Boolean, Boolean, Boolean, Boolean, String?) -> Unit,
    onRequestDelete: (() -> Unit)?
) {
    var refuelDate by remember { mutableStateOf(editing?.refuelDate ?: today) }
    var odometerText by remember {
        mutableStateOf(
            (editing?.odometerKm ?: vehicle.currentOdometerKm).let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }
        )
    }
    var fuelType by remember { mutableStateOf(editing?.fuelType ?: CommonFuelTypes.first()) }
    var volumeText by remember {
        mutableStateOf(editing?.volumeLiters?.toString().orEmpty())
    }
    var pricePerLiterText by remember {
        mutableStateOf(editing?.pricePerLiter?.toLong()?.toString().orEmpty())
    }
    var totalCostText by remember {
        mutableStateOf(editing?.totalCost?.toLong()?.toString().orEmpty())
    }
    var isFullTank by remember { mutableStateOf(editing?.isFullTank ?: true) }
    var isMissedPrevious by remember { mutableStateOf(editing?.isMissedPrevious ?: false) }
    var syncOdometer by remember { mutableStateOf(editing == null) }
    var recordExpense by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf(editing?.notes.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = refuelDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                JejakRodaTextButton(
                    text = "Pilih",
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            refuelDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                )
            },
            dismissButton = {
                JejakRodaTextButton(text = "Batal", onClick = { showDatePicker = false })
            }
        ) {
            DatePicker(state = state)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (editing == null) "Catat Pengisian BBM" else "Edit Catatan BBM",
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
                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, JejakRodaTheme.colors.borderStrong)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Tanggal Pengisian",
                                style = MaterialTheme.typography.labelSmall,
                                color = JejakRodaTheme.colors.textSecondary
                            )
                            Text(
                                text = Formatters.formatShortDate(refuelDate),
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

                JejakRodaDropdownField(
                    label = "Jenis BBM",
                    selectedText = fuelType,
                    options = CommonFuelTypes,
                    optionLabel = { it },
                    onOptionSelected = { fuelType = it }
                )

                JejakRodaNumberField(
                    value = odometerText,
                    onValueChange = { odometerText = it },
                    label = "Odometer Saat Pengisian",
                    suffixText = "km"
                )

                JejakRodaNumberField(
                    value = volumeText,
                    onValueChange = { raw ->
                        volumeText = raw
                        val vol = raw.replace(",", ".").toDoubleOrNull()
                        val ppl = pricePerLiterText.replace(",", ".").toDoubleOrNull()
                        if (vol != null && ppl != null && vol > 0 && ppl > 0) {
                            totalCostText = (vol * ppl).toLong().toString()
                        }
                    },
                    label = "Volume BBM",
                    allowDecimal = true,
                    suffixText = "L"
                )

                JejakRodaNumberField(
                    value = pricePerLiterText,
                    onValueChange = { raw ->
                        pricePerLiterText = raw
                        val vol = volumeText.replace(",", ".").toDoubleOrNull()
                        val ppl = raw.replace(",", ".").toDoubleOrNull()
                        if (vol != null && ppl != null && vol > 0 && ppl > 0) {
                            totalCostText = (vol * ppl).toLong().toString()
                        }
                    },
                    label = "Harga per Liter"
                )

                JejakRodaNumberField(
                    value = totalCostText,
                    onValueChange = { totalCostText = it },
                    label = "Total Pembayaran"
                )

                FuelToggleRow(
                    title = "Isi Penuh (Full Tank)",
                    subtitle = "Disarankan untuk hasil km/L yang akurat",
                    checked = isFullTank,
                    onCheckedChange = { isFullTank = it }
                )
                FuelToggleRow(
                    title = "Ada Pengisian Sebelumnya Terlewat",
                    subtitle = "Memutus segmen agar rata-rata tidak bias",
                    checked = isMissedPrevious,
                    onCheckedChange = { isMissedPrevious = it }
                )
                FuelToggleRow(
                    title = "Perbarui Odometer Kendaraan",
                    subtitle = "Sinkronkan kilometer jika lebih baru",
                    checked = syncOdometer,
                    onCheckedChange = { syncOdometer = it }
                )
                FuelToggleRow(
                    title = "Catat ke Pengeluaran (Kategori BBM)",
                    subtitle = "Sinkron 1:1 tanpa pencatatan ganda",
                    checked = recordExpense,
                    onCheckedChange = { recordExpense = it }
                )

                JejakRodaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Catatan (Opsional)",
                    singleLine = false,
                    maxLines = 2
                )

                if (onRequestDelete != null) {
                    JejakRodaTextButton(
                        text = "Hapus Catatan BBM Ini",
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
                    val odo = odometerText.replace(",", ".").toDoubleOrNull() ?: -1.0
                    val vol = volumeText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val ppl = pricePerLiterText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val total = totalCostText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    onSave(
                        refuelDate, odo, vol, ppl, total, fuelType,
                        isFullTank, isMissedPrevious, syncOdometer, recordExpense, notes
                    )
                }
            )
        },
        dismissButton = {
            JejakRodaTextButton(text = "Batal", onClick = onDismiss)
        }
    )
}

@Composable
private fun FuelToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = JejakRodaTheme.colors.textSecondary
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
