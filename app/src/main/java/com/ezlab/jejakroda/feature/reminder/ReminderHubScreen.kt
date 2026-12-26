package com.ezlab.jejakroda.feature.reminder

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.R
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaInlineBanner
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaLoadingSkeleton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaSecondaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextButton
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.DocumentExpiryStatus
import com.ezlab.jejakroda.domain.model.EvaluatedMaintenanceSchedule
import com.ezlab.jejakroda.domain.model.EvaluatedVehicleDocument
import com.ezlab.jejakroda.feature.maintenance.MaintenanceScheduleRowCard
import org.koin.androidx.compose.koinViewModel
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderHubScreen(
    onScheduleClick: (String) -> Unit,
    onDocumentClick: (String) -> Unit = {},
    viewModel: ReminderHubViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissionState()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshPermissionState()
        viewModel.effects.collect { effect ->
            when (effect) {
                is ReminderHubUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_reminders),
                        style = MaterialTheme.typography.headlineMedium
                    )
                },
                actions = {
                    IconButton(onClick = viewModel::onTriggerManualCheck) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Cek Notifikasi Sekarang"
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
            // Banner Izin Notifikasi Android 13+
            if (!uiState.hasNotificationPermission) {
                Column(
                    modifier = Modifier.padding(horizontal = JejakRodaTheme.spacing.md, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JejakRodaInlineBanner(
                        message = "Izin notifikasi belum aktif. Aktifkan izin agar Jejak Roda dapat mengingatkan jadwal servis secara otomatis.",
                        isWarning = true
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        JejakRodaSecondaryButton(
                            text = "Aktifkan Izin Notifikasi",
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Filter Kendaraan
            if (uiState.vehicles.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = JejakRodaTheme.spacing.md, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedVehicleId == null,
                        onClick = { viewModel.onVehicleFilterSelected(null) },
                        label = { Text("Semua Kendaraan") }
                    )
                    uiState.vehicles.forEach { v ->
                        FilterChip(
                            selected = uiState.selectedVehicleId == v.id,
                            onClick = { viewModel.onVehicleFilterSelected(v.id) },
                            label = { Text(v.name) }
                        )
                    }
                }
            }

            when {
                uiState.isLoading -> JejakRodaLoadingSkeleton()
                uiState.isAllHealthy -> JejakRodaEmptyState(
                    icon = Icons.Rounded.CheckCircle,
                    title = "Semua Kendaraan Terawat Baik!",
                    description = "Belum ada komponen yang mendekati, jatuh tempo, atau terlambat jadwal perawatannya.",
                    modifier = Modifier.weight(1f)
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = JejakRodaTheme.spacing.md,
                            end = JejakRodaTheme.spacing.md,
                            top = 6.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.sm)
                    ) {
                        if (uiState.urgentDocuments.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Dokumen & Pajak (${uiState.urgentDocuments.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = JejakRodaTheme.colors.statusDue
                                )
                            }
                            items(uiState.urgentDocuments, key = { "doc-${it.document.id}" }) { item ->
                                DocumentReminderCard(
                                    item = item,
                                    showVehicle = uiState.selectedVehicleId == null,
                                    onOpenDocuments = { onDocumentClick(item.vehicle.id) },
                                    onSnooze = { viewModel.onSnoozeDocument(item, 3) }
                                )
                            }
                        }

                        if (uiState.overdueItems.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Terlambat (${uiState.overdueItems.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = JejakRodaTheme.colors.statusOverdue
                                )
                            }
                            items(uiState.overdueItems, key = { "ov-${it.schedule.id}" }) { item ->
                                ReminderItemWithSnooze(
                                    item = item,
                                    unit = uiState.distanceUnit,
                                    showVehicle = uiState.selectedVehicleId == null,
                                    onOpenDetail = { onScheduleClick(item.schedule.id) },
                                    onSnooze = { viewModel.onSnoozeItem(item, 3) }
                                )
                            }
                        }

                        if (uiState.dueItems.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Jatuh Tempo (${uiState.dueItems.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = JejakRodaTheme.colors.statusDue
                                )
                            }
                            items(uiState.dueItems, key = { "due-${it.schedule.id}" }) { item ->
                                ReminderItemWithSnooze(
                                    item = item,
                                    unit = uiState.distanceUnit,
                                    showVehicle = uiState.selectedVehicleId == null,
                                    onOpenDetail = { onScheduleClick(item.schedule.id) },
                                    onSnooze = { viewModel.onSnoozeItem(item, 3) }
                                )
                            }
                        }

                        if (uiState.approachingItems.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Segera Datang (${uiState.approachingItems.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = JejakRodaTheme.colors.statusApproaching
                                )
                            }
                            items(uiState.approachingItems, key = { "app-${it.schedule.id}" }) { item ->
                                ReminderItemWithSnooze(
                                    item = item,
                                    unit = uiState.distanceUnit,
                                    showVehicle = uiState.selectedVehicleId == null,
                                    onOpenDetail = { onScheduleClick(item.schedule.id) },
                                    onSnooze = { viewModel.onSnoozeItem(item, 3) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentReminderCard(
    item: EvaluatedVehicleDocument,
    showVehicle: Boolean,
    onOpenDocuments: () -> Unit,
    onSnooze: () -> Unit
) {
    val (badgeLabel, badgeBg, badgeFg) = when (item.evaluation.status) {
        DocumentExpiryStatus.EXPIRED -> Triple(
            "Kedaluwarsa ${abs(item.evaluation.remainingDays)} hr",
            JejakRodaTheme.colors.statusOverdueContainer,
            JejakRodaTheme.colors.statusOverdue
        )
        DocumentExpiryStatus.DUE_TODAY -> Triple(
            "Jatuh Tempo Hari Ini",
            JejakRodaTheme.colors.statusDueContainer,
            JejakRodaTheme.colors.statusDue
        )
        else -> Triple(
            "Sisa ${item.evaluation.remainingDays} hari",
            JejakRodaTheme.colors.statusApproachingContainer,
            JejakRodaTheme.colors.statusApproaching
        )
    }

    Column {
        JejakRodaCard(onClick = onOpenDocuments) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (showVehicle) {
                        Text(
                            text = item.vehicle.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = JejakRodaTheme.colors.textSecondary
                        )
                    }
                    Text(
                        text = item.document.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = JejakRodaTheme.colors.textPrimary
                    )
                    Text(
                        text = "Berlaku s/d ${Formatters.formatShortDate(item.document.expiryDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = JejakRodaTheme.colors.textSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            JejakRodaTextButton(text = "Tunda 3 Hari", onClick = onSnooze)
            JejakRodaTextButton(text = "Kelola Dokumen", onClick = onOpenDocuments)
        }
    }
}

@Composable
private fun ReminderItemWithSnooze(
    item: EvaluatedMaintenanceSchedule,
    unit: DistanceUnit,
    showVehicle: Boolean,
    onOpenDetail: () -> Unit,
    onSnooze: () -> Unit
) {
    Column {
        MaintenanceScheduleRowCard(
            item = item,
            distanceUnit = unit,
            onClick = onOpenDetail,
            showVehicleName = showVehicle
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            JejakRodaTextButton(text = "Tunda 3 Hari", onClick = onSnooze)
            JejakRodaTextButton(text = "Lihat Detail", onClick = onOpenDetail)
        }
    }
}
