package com.ezlab.jejakroda.feature.report

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaHeroCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaLoadingSkeleton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaSecondaryButton
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.MonthlyExpensePoint
import com.ezlab.jejakroda.domain.model.ReportExportFormat
import com.ezlab.jejakroda.domain.model.ReportPeriodFilter
import com.ezlab.jejakroda.domain.model.VehicleCostComparison
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    initialVehicleId: String? = null,
    onBackClick: () -> Unit,
    viewModel: ReportViewModel = koinViewModel(parameters = { parametersOf(initialVehicleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ReportExportFormat.PDF.mimeType)
    ) { uri ->
        if (uri != null) viewModel.onExportToUri(ReportExportFormat.PDF, uri.toString())
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ReportExportFormat.CSV.mimeType)
    ) { uri ->
        if (uri != null) viewModel.onExportToUri(ReportExportFormat.CSV, uri.toString())
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ReportUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
                is ReportUiEffect.ShareFile -> {
                    val file = File(effect.absolutePath)
                    val contentUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = effect.mimeType
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Laporan Jejak Roda"))
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Laporan & Statistik",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Filter Periode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = JejakRodaTheme.spacing.md, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriodFilter.entries.forEach { period ->
                    FilterChip(
                        selected = uiState.selectedPeriod == period,
                        onClick = { viewModel.onPeriodSelected(period) },
                        label = { Text(period.displayLabel()) }
                    )
                }
            }

            // Filter Kendaraan
            if (uiState.vehicles.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = JejakRodaTheme.spacing.md, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedVehicleId == null,
                        onClick = { viewModel.onVehicleSelected(null) },
                        label = { Text("Semua Kendaraan") }
                    )
                    uiState.vehicles.forEach { v ->
                        FilterChip(
                            selected = uiState.selectedVehicleId == v.id,
                            onClick = { viewModel.onVehicleSelected(v.id) },
                            label = { Text(v.name) }
                        )
                    }
                }
            }

            when {
                uiState.isLoading -> JejakRodaLoadingSkeleton()
                uiState.vehicles.isEmpty() -> JejakRodaEmptyState(
                    icon = Icons.Rounded.Assessment,
                    title = "Belum Ada Data Laporan",
                    description = "Tambahkan kendaraan dan catat servis atau pengeluaran untuk melihat statistik lengkap dan mengekspor laporan PDF/CSV.",
                    modifier = Modifier.weight(1f)
                )
                else -> {
                    val report = uiState.report
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = JejakRodaTheme.spacing.md,
                            end = JejakRodaTheme.spacing.md,
                            top = 6.dp,
                            bottom = 32.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.sm)
                    ) {
                        // Hero KPI
                        item(key = "report-kpi-hero") {
                            JejakRodaHeroCard {
                                Text(
                                    text = "Total Pengeluaran (${report.period.displayLabel()})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.78f)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = Formatters.formatCurrency(report.totalExpense, uiState.currencyCode),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = JejakRodaTheme.colors.brandAccent
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    KpiStatColumn(
                                        label = "Jarak Tempuh",
                                        value = Formatters.formatDistance(report.totalDistanceKm, uiState.distanceUnit)
                                    )
                                    KpiStatColumn(
                                        label = "Frekuensi Servis",
                                        value = "${report.serviceCount}x"
                                    )
                                    KpiStatColumn(
                                        label = "Rata-Rata Servis",
                                        value = Formatters.formatCurrency(report.averageServiceCost, uiState.currencyCode),
                                        alignEnd = true
                                    )
                                }
                            }
                        }

                        // Grafik Tren Pengeluaran Bulanan
                        if (report.monthlyTrend.isNotEmpty()) {
                            item(key = "report-monthly-trend") {
                                MonthlyExpenseBarChartCard(
                                    points = report.monthlyTrend,
                                    currencyCode = uiState.currencyCode
                                )
                            }
                        }

                        // Perbandingan Biaya antar Kendaraan
                        if (report.vehicleComparisons.isNotEmpty()) {
                            item(key = "report-vehicle-comparison") {
                                VehicleComparisonCard(
                                    comparisons = report.vehicleComparisons,
                                    currencyCode = uiState.currencyCode
                                )
                            }
                        }

                        // Top 5 Komponen Paling Sering Diganti
                        if (report.topComponents.isNotEmpty()) {
                            item(key = "report-top-components") {
                                JejakRodaCard {
                                    Text(
                                        text = "Komponen Paling Sering Diganti",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        report.topComponents.forEachIndexed { idx, comp ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${idx + 1}. ${comp.componentName}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "${comp.replacementCount}x • ${Formatters.formatCurrency(comp.totalCost, uiState.currencyCode)}",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Ekspor Laporan PDF & CSV (100% Offline)
                        item(key = "report-export-card") {
                            JejakRodaCard {
                                Text(
                                    text = "Ekspor Laporan Offline",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Unduh atau bagikan ringkasan statistik dan ${report.exportRows.size} baris transaksi dalam format PDF (A4) atau CSV (Excel/Sheets).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JejakRodaTheme.colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    JejakRodaPrimaryButton(
                                        text = "Simpan PDF",
                                        isLoading = uiState.isExporting,
                                        onClick = {
                                            createPdfLauncher.launch("JejakRoda_Laporan_${report.generatedDate}.pdf")
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    JejakRodaSecondaryButton(
                                        text = "Bagikan PDF",
                                        enabled = !uiState.isExporting,
                                        onClick = { viewModel.onShareReport(ReportExportFormat.PDF) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    JejakRodaSecondaryButton(
                                        text = "Simpan CSV",
                                        enabled = !uiState.isExporting,
                                        onClick = {
                                            createCsvLauncher.launch("JejakRoda_Laporan_${report.generatedDate}.csv")
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    JejakRodaSecondaryButton(
                                        text = "Bagikan CSV",
                                        enabled = !uiState.isExporting,
                                        onClick = { viewModel.onShareReport(ReportExportFormat.CSV) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiStatColumn(label: String, value: String, alignEnd: Boolean = false) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.72f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = JejakRodaTheme.colors.onHeroContainer
        )
    }
}

@Composable
private fun MonthlyExpenseBarChartCard(
    points: List<MonthlyExpensePoint>,
    currencyCode: CurrencyCode
) {
    val barColor = JejakRodaTheme.colors.brandAccent
    val trackColor = JejakRodaTheme.colors.borderSubtle
    val maxAmount = (points.maxOfOrNull { it.totalAmount } ?: 0.0).coerceAtLeast(1.0)

    JejakRodaCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Perkembangan Biaya Bulanan",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Maks ${Formatters.formatCurrency(points.maxOfOrNull { it.totalAmount } ?: 0.0, currencyCode)}",
                style = MaterialTheme.typography.labelSmall,
                color = JejakRodaTheme.colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val slotW = size.width / points.size.coerceAtLeast(1)
            val barW = (slotW * 0.56f).coerceIn(10.dp.toPx(), 36.dp.toPx())
            points.forEachIndexed { idx, pt ->
                val x = idx * slotW + (slotW - barW) / 2f
                val ratio = (pt.totalAmount / maxAmount).toFloat().coerceIn(0f, 1f)
                val barH = (size.height * ratio).coerceAtLeast(if (pt.totalAmount > 0) 6.dp.toPx() else 3.dp.toPx())
                drawRoundRect(
                    color = trackColor.copy(alpha = 0.45f),
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                if (pt.totalAmount > 0) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = JejakRodaTheme.colors.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleComparisonCard(
    comparisons: List<VehicleCostComparison>,
    currencyCode: CurrencyCode
) {
    val maxTotal = (comparisons.maxOfOrNull { it.totalExpense } ?: 0.0).coerceAtLeast(1.0)

    JejakRodaCard {
        Text(
            text = "Perbandingan Biaya Antar Kendaraan",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            comparisons.forEach { comp ->
                val ratio = (comp.totalExpense / maxTotal).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = comp.vehicleName,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = Formatters.formatCurrency(comp.totalExpense, currencyCode),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(JejakRodaTheme.colors.borderSubtle)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio.coerceAtLeast(if (comp.totalExpense > 0) 0.04f else 0f))
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(JejakRodaTheme.colors.brandAccent)
                        )
                    }
                    Text(
                        text = "Servis ${Formatters.formatCurrency(comp.serviceExpense, currencyCode)} • BBM ${Formatters.formatCurrency(comp.fuelExpense, currencyCode)} • Lainnya ${Formatters.formatCurrency(comp.otherExpense, currencyCode)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = JejakRodaTheme.colors.textSecondary
                    )
                }
            }
        }
    }
}

fun ReportPeriodFilter.displayLabel(): String = when (this) {
    ReportPeriodFilter.THIS_MONTH -> "Bulan Ini"
    ReportPeriodFilter.LAST_6_MONTHS -> "6 Bulan"
    ReportPeriodFilter.THIS_YEAR -> "Tahun Ini"
    ReportPeriodFilter.ALL -> "Semua"
}
