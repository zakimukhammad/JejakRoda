package com.ezlab.jejakroda.feature.odometer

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.ChartPoint
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDangerDialog
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaFullScreenLoader
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaNumberField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextField
import com.ezlab.jejakroda.core.designsystem.component.OdometerLineChart
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.OdometerLog
import com.ezlab.jejakroda.domain.model.VehicleType
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OdometerHistoryScreen(
    vehicleId: String,
    onBackClick: () -> Unit,
    onRecordOdometerClick: (String) -> Unit,
    viewModel: OdometerHistoryViewModel = koinViewModel(parameters = { parametersOf(vehicleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is OdometerHistoryUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    val isBicycle = uiState.vehicle?.vehicleType == VehicleType.BICYCLE

    // Dialog Koreksi Odometer
    uiState.correctionDialog?.let { dialog ->
        AlertDialog(
            onDismissRequest = viewModel::onDismissCorrection,
            title = { Text("Koreksi Catatan Odometer", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Koreksi akan menghitung ulang selisih dan jarak kumulatif secara konsisten.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JejakRodaTheme.colors.textSecondary
                    )
                    JejakRodaNumberField(
                        value = dialog.newKmText,
                        onValueChange = viewModel::onCorrectionKmChanged,
                        label = "Kilometer Baru *",
                        allowDecimal = isBicycle,
                        suffixText = "km",
                        errorText = dialog.errorText
                    )
                    JejakRodaTextField(
                        value = dialog.reason,
                        onValueChange = viewModel::onCorrectionReasonChanged,
                        label = "Alasan Koreksi *",
                        placeholder = "Mis. Salah ketik angka"
                    )
                }
            },
            confirmButton = {
                JejakRodaPrimaryButton(text = "Simpan Koreksi", onClick = viewModel::onConfirmCorrection)
            },
            dismissButton = {
                JejakRodaTextButton(text = "Batal", onClick = viewModel::onDismissCorrection)
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Dialog Hapus
    uiState.deleteTarget?.let { target ->
        JejakRodaDangerDialog(
            title = "Hapus Catatan Odometer?",
            message = "Menghapus entri ${Formatters.formatDistance(target.odometerKm, uiState.distanceUnit, isBicycle)} akan menghitung ulang rantai odometer kendaraan ini.",
            confirmText = "Hapus",
            onConfirm = viewModel::onConfirmDelete,
            onDismiss = viewModel::onDismissDelete
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.vehicle?.let { "Odometer • ${it.name}" } ?: "Histori Odometer",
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onRecordOdometerClick(vehicleId) },
                containerColor = JejakRodaTheme.colors.brandAccent,
                contentColor = JejakRodaTheme.colors.onBrandAccent
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Catat Kilometer")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (uiState.isLoading) {
            JejakRodaFullScreenLoader(modifier = Modifier.padding(padding))
            return@Scaffold
        }

        val logsAsc = uiState.logsDesc.asReversed()
        val chartPoints = logsAsc.map {
            ChartPoint(
                label = Formatters.formatShortDate(it.recordedDate),
                value = it.cumulativeDistanceKm
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = JejakRodaTheme.spacing.md,
                end = JejakRodaTheme.spacing.md,
                top = JejakRodaTheme.spacing.sm,
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.sm)
        ) {
            // Metrik Ringkasan
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricBox(
                        label = "Odometer Saat Ini",
                        value = Formatters.formatDistance(uiState.metrics.currentOdometerKm, uiState.distanceUnit, isBicycle),
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = "Rata-rata Bulanan",
                        value = uiState.metrics.averageMonthlyKm?.let {
                            Formatters.formatDistance(it, uiState.distanceUnit, false)
                        } ?: "Belum cukup data",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Grafik Perkembangan Kilometer
            item {
                JejakRodaCard {
                    Text(
                        text = "Grafik Perkembangan Jarak",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OdometerLineChart(
                        points = chartPoints,
                        minLabel = chartPoints.minOfOrNull { it.value }?.let {
                            Formatters.formatDistance(it, uiState.distanceUnit, isBicycle)
                        } ?: "-",
                        maxLabel = chartPoints.maxOfOrNull { it.value }?.let {
                            Formatters.formatDistance(it, uiState.distanceUnit, isBicycle)
                        } ?: "-"
                    )
                }
            }

            item {
                Text(
                    text = "Riwayat Pencatatan (${uiState.logsDesc.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(items = uiState.logsDesc, key = { it.id }) { log ->
                OdometerLogRow(
                    log = log,
                    distanceUnit = uiState.distanceUnit,
                    isBicycle = isBicycle,
                    canDelete = uiState.logsDesc.size > 1,
                    onCorrect = { viewModel.onOpenCorrection(log) },
                    onDelete = { viewModel.onRequestDelete(log) }
                )
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    JejakRodaCard(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = JejakRodaTheme.colors.textSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = JejakRodaTheme.colors.textPrimary
        )
    }
}

@Composable
private fun OdometerLogRow(
    log: OdometerLog,
    distanceUnit: DistanceUnit,
    isBicycle: Boolean,
    canDelete: Boolean,
    onCorrect: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    JejakRodaCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = Formatters.formatDistance(log.odometerKm, distanceUnit, isBicycle),
                        style = MaterialTheme.typography.titleMedium
                    )
                    OdometerTypeChip(entryType = log.entryType)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append(Formatters.formatShortDate(log.recordedDate))
                        if (log.deltaKm > 0.0) {
                            append(" • +")
                            append(Formatters.formatDistance(log.deltaKm, distanceUnit, isBicycle))
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
                if (!log.notes.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = log.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = JejakRodaTheme.colors.textSecondary
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(imageVector = Icons.Rounded.MoreVert, contentDescription = "Opsi")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Koreksi Angka") },
                        onClick = {
                            menuExpanded = false
                            onCorrect()
                        }
                    )
                    if (canDelete) {
                        DropdownMenuItem(
                            text = { Text("Hapus", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OdometerTypeChip(entryType: OdometerEntryType) {
    val label = when (entryType) {
        OdometerEntryType.INITIAL -> "Awal"
        OdometerEntryType.REGULAR -> "Rutin"
        OdometerEntryType.CORRECTION -> "Koreksi"
        OdometerEntryType.RESET_OR_REPLACEMENT -> "Reset"
        OdometerEntryType.SERVICE_SYNC -> "Servis"
        OdometerEntryType.FUEL_SYNC -> "BBM"
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(JejakRodaTheme.colors.brandAccentSubtle)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = JejakRodaTheme.colors.onBrandAccentSubtle
        )
    }
}
