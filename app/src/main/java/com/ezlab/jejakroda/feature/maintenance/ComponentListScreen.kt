package com.ezlab.jejakroda.feature.maintenance

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaInlineBanner
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaLoadingSkeleton
import com.ezlab.jejakroda.core.designsystem.component.MaintenanceProgressBar
import com.ezlab.jejakroda.core.designsystem.component.MaintenanceStatusBadge
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.EvaluatedMaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComponentListScreen(
    vehicleId: String,
    onBackClick: () -> Unit,
    onAddScheduleClick: (String) -> Unit,
    onScheduleClick: (String) -> Unit,
    viewModel: ComponentListViewModel = koinViewModel(parameters = { parametersOf(vehicleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ComponentListUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.vehicle?.let { "Komponen • ${it.name}" } ?: "Daftar Komponen",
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
                onClick = { onAddScheduleClick(vehicleId) },
                containerColor = JejakRodaTheme.colors.brandAccent,
                contentColor = JejakRodaTheme.colors.onBrandAccent
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Tambah Komponen")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = JejakRodaTheme.spacing.md, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.selectedStatusFilter == null,
                    onClick = { viewModel.onStatusFilterSelected(null) },
                    label = { Text("Semua") }
                )
                listOf(
                    MaintenanceStatus.OVERDUE to "Terlambat",
                    MaintenanceStatus.DUE to "Jatuh Tempo",
                    MaintenanceStatus.APPROACHING to "Segera",
                    MaintenanceStatus.NORMAL to "Normal"
                ).forEach { (status, label) ->
                    FilterChip(
                        selected = uiState.selectedStatusFilter == status,
                        onClick = { viewModel.onStatusFilterSelected(status) },
                        label = { Text(label) }
                    )
                }
            }

            JejakRodaInlineBanner(
                message = "Jadwal acuan awal dapat disesuaikan dan wajib mengacu pada buku manual atau rekomendasi pabrikan kendaraan Anda.",
                modifier = Modifier.padding(horizontal = JejakRodaTheme.spacing.md, vertical = 4.dp)
            )

            when {
                uiState.isLoading -> JejakRodaLoadingSkeleton()
                uiState.schedules.isEmpty() -> JejakRodaEmptyState(
                    icon = Icons.Rounded.Build,
                    title = if (uiState.selectedStatusFilter != null) {
                        "Tidak Ada Komponen pada Status Ini"
                    } else {
                        "Belum Ada Jadwal Komponen"
                    },
                    description = if (uiState.selectedStatusFilter != null) {
                        "Pilih filter 'Semua' untuk melihat seluruh jadwal komponen kendaraan."
                    } else {
                        "Terapkan template perawatan awal atau tambahkan komponen secara manual."
                    },
                    actionText = if (uiState.selectedStatusFilter == null) "Terapkan Template Awal" else null,
                    onActionClick = if (uiState.selectedStatusFilter == null) viewModel::onApplyTemplates else null,
                    modifier = Modifier.weight(1f)
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = JejakRodaTheme.spacing.md,
                            end = JejakRodaTheme.spacing.md,
                            top = 4.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.sm)
                    ) {
                        items(items = uiState.schedules, key = { it.schedule.id }) { item ->
                            MaintenanceScheduleRowCard(
                                item = item,
                                distanceUnit = uiState.distanceUnit,
                                onClick = { onScheduleClick(item.schedule.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MaintenanceScheduleRowCard(
    item: EvaluatedMaintenanceSchedule,
    distanceUnit: DistanceUnit,
    onClick: () -> Unit,
    showVehicleName: Boolean = false
) {
    val eval = item.evaluation
    val pct = (eval.rawOverallProgress * 100).roundToInt().coerceAtLeast(0)

    JejakRodaCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.schedule.customName,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = buildString {
                        if (showVehicleName) {
                            append(item.vehicle.name)
                            append(" • ")
                        }
                        append(item.schedule.intervalSummary(distanceUnit))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
            }
            MaintenanceStatusBadge(status = eval.status)
        }
        Spacer(modifier = Modifier.height(10.dp))
        MaintenanceProgressBar(progress = eval.overallProgress, status = eval.status)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = eval.remainingSummary(distanceUnit),
                style = MaterialTheme.typography.bodySmall,
                color = JejakRodaTheme.colors.textSecondary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelSmall,
                color = JejakRodaTheme.colors.textPrimary
            )
        }
    }
}
