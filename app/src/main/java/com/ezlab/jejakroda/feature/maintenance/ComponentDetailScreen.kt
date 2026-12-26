package com.ezlab.jejakroda.feature.maintenance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaBottomSheet
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDangerDialog
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaErrorState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaFullScreenLoader
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaInlineBanner
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaNumberField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaSecondaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextField
import com.ezlab.jejakroda.core.designsystem.component.MaintenanceProgressBar
import com.ezlab.jejakroda.core.designsystem.component.MaintenanceStatusBadge
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.TriggerSource
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComponentDetailScreen(
    scheduleId: String,
    onBackClick: () -> Unit,
    onEditScheduleClick: (vehicleId: String, scheduleId: String) -> Unit,
    onRecordServiceClick: (vehicleId: String) -> Unit,
    viewModel: ComponentDetailViewModel = koinViewModel(parameters = { parametersOf(scheduleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ComponentDetailUiEffect.Deleted -> onBackClick()
                is ComponentDetailUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    val evaluated = uiState.evaluated

    if (uiState.showDeleteDialog && evaluated != null) {
        JejakRodaDangerDialog(
            title = "Hapus Jadwal ${evaluated.schedule.customName}?",
            message = "Jadwal pengingat ini akan dihapus, namun seluruh histori penggantian komponen sebelumnya tetap tersimpan secara permanen.",
            confirmText = "Hapus Jadwal",
            onConfirm = viewModel::onConfirmDelete,
            onDismiss = viewModel::onDismissDelete
        )
    }

    uiState.quickReplaceSheet?.let { sheet ->
        JejakRodaBottomSheet(
            title = "Tandai Sudah Diganti / Diperiksa",
            onDismiss = viewModel::onDismissQuickReplace
        ) {
            JejakRodaNumberField(
                value = sheet.odometerText,
                onValueChange = viewModel::onQuickReplaceKmChanged,
                label = "Kilometer Saat Penggantian *",
                suffixText = "km",
                errorText = sheet.errorText
            )
            Spacer(modifier = Modifier.height(10.dp))
            JejakRodaNumberField(
                value = sheet.costText,
                onValueChange = viewModel::onQuickReplaceCostChanged,
                label = "Biaya (Opsional)",
                suffixText = "Rp"
            )
            Spacer(modifier = Modifier.height(10.dp))
            JejakRodaDropdownField(
                label = "Kondisi Hasil",
                selectedText = sheet.conditionStatus.displayLabel(),
                options = ConditionStatus.entries,
                optionLabel = { it.displayLabel() },
                onOptionSelected = viewModel::onQuickReplaceConditionChanged
            )
            Spacer(modifier = Modifier.height(10.dp))
            JejakRodaTextField(
                value = sheet.notes,
                onValueChange = viewModel::onQuickReplaceNotesChanged,
                label = "Catatan (Opsional)",
                placeholder = "Mis. Merek oli / keterangan bengkel"
            )
            Spacer(modifier = Modifier.height(16.dp))
            JejakRodaPrimaryButton(
                text = "Simpan & Reset Jadwal",
                onClick = viewModel::onConfirmQuickReplace,
                isLoading = sheet.isSubmitting,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = evaluated?.schedule?.customName ?: "Detail Komponen",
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
                    if (evaluated != null) {
                        IconButton(onClick = { onEditScheduleClick(evaluated.vehicle.id, evaluated.schedule.id) }) {
                            Icon(imageVector = Icons.Rounded.Edit, contentDescription = "Edit Jadwal")
                        }
                        IconButton(onClick = viewModel::onRequestDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus Jadwal",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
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
        when {
            uiState.isLoading -> JejakRodaFullScreenLoader(modifier = Modifier.padding(padding))
            evaluated == null -> JejakRodaErrorState(
                message = "Jadwal komponen tidak ditemukan.",
                onRetry = onBackClick,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
            else -> {
                val schedule = evaluated.schedule
                val eval = evaluated.evaluation
                val unit = uiState.distanceUnit

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(JejakRodaTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.md)
                ) {
                    Text(
                        text = "${evaluated.vehicle.name} • ${schedule.intervalSummary(unit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = JejakRodaTheme.colors.textSecondary
                    )

                    if (eval.hasOdometerAnomaly) {
                        JejakRodaInlineBanner(
                            message = "Anomali odometer terdeteksi: jarak kumulatif kendaraan lebih kecil dari catatan penggantian terakhir.",
                            isWarning = true
                        )
                    }

                    // Kartu Progres Ganda (KM & Waktu)
                    JejakRodaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MaintenanceStatusBadge(status = eval.status)
                            if (eval.triggerSource != TriggerSource.NONE) {
                                Text(
                                    text = "Pemicu: ${eval.triggerSource.displayLabel()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = JejakRodaTheme.colors.textSecondary
                                )
                            }
                        }

                        if (eval.kmProgress != null && eval.kmStatus != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Progres Kilometer", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${(eval.kmProgress * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            MaintenanceProgressBar(
                                progress = eval.kmProgress.toFloat(),
                                status = eval.kmStatus
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Target: ${eval.targetOdometerKm?.let { Formatters.formatDistance(it, unit) } ?: "-"} • Saat ini: ${Formatters.formatDistance(evaluated.vehicle.currentOdometerKm, unit)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = JejakRodaTheme.colors.textSecondary
                            )
                        }

                        if (eval.timeProgress != null && eval.timeStatus != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Progres Waktu", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${(eval.timeProgress * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            MaintenanceProgressBar(
                                progress = eval.timeProgress.toFloat(),
                                status = eval.timeStatus
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Target Tanggal: ${eval.targetDate?.let { Formatters.formatFullDate(it) } ?: "-"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = JejakRodaTheme.colors.textSecondary
                            )
                        }
                    }

                    // Prediksi Jadwal Servis (V1.1 — ServicePredictionEngine)
                    uiState.prediction?.let { pred ->
                        JejakRodaCard {
                            Text(
                                text = "Prediksi Jadwal Servis",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            if (pred.hasSufficientData && pred.predictedDate != null) {
                                Text(
                                    text = "Estimasi: ${Formatters.formatFullDate(pred.predictedDate)}" +
                                        (pred.estimatedDaysUntilDue?.let { d ->
                                            if (d > 0) " (~$d hari lagi)" else " (sekarang)"
                                        } ?: ""),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = JejakRodaTheme.colors.brandAccent
                                )
                                pred.averageDailyKm?.let { avg ->
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Berdasarkan rata-rata pemakaian ${Formatters.formatDistance(avg, unit, allowDecimal = true)}/hari (90 hari terakhir).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JejakRodaTheme.colors.textSecondary
                                    )
                                }
                                pred.infoMessage?.let { note ->
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JejakRodaTheme.colors.textSecondary
                                    )
                                }
                            } else if (!pred.infoMessage.isNullOrBlank()) {
                                Text(
                                    text = pred.infoMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JejakRodaTheme.colors.textSecondary
                                )
                            }
                        }
                    }

                    // Toggle Pengingat
                    JejakRodaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pengingat Aktif", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Tampilkan pengingat saat mendekati atau melewati jadwal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JejakRodaTheme.colors.textSecondary
                                )
                            }
                            Switch(
                                checked = schedule.isReminderEnabled,
                                onCheckedChange = viewModel::onToggleReminder
                            )
                        }
                    }

                    // 2 Tombol Aksi Utama
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        JejakRodaPrimaryButton(
                            text = "Tandai Diganti",
                            onClick = viewModel::onOpenQuickReplace,
                            modifier = Modifier.weight(1f)
                        )
                        JejakRodaSecondaryButton(
                            text = "Catat Servis",
                            onClick = { onRecordServiceClick(evaluated.vehicle.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Histori Penggantian Permanen
                    Text(
                        text = "Histori Penggantian (${uiState.historyLogs.size})",
                        style = MaterialTheme.typography.titleMedium
                    )

                    if (uiState.historyLogs.isEmpty()) {
                        JejakRodaCard {
                            Text(
                                text = "Belum ada catatan penggantian komponen ini. Riwayat penggantian akan tersimpan permanen di sini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = JejakRodaTheme.colors.textSecondary
                            )
                        }
                    } else {
                        JejakRodaCard {
                            uiState.historyLogs.forEachIndexed { idx, log ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${Formatters.formatShortDate(log.performedDate)} • ${Formatters.formatDistance(log.odometerKm, unit)}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        if (!log.notes.isNullOrBlank()) {
                                            Text(
                                                text = log.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = JejakRodaTheme.colors.textSecondary
                                            )
                                        }
                                    }
                                    if (log.cost > 0.0) {
                                        Text(
                                            text = Formatters.formatCurrency(log.cost, uiState.currencyCode),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                                if (idx < uiState.historyLogs.lastIndex) {
                                    HorizontalDivider(color = JejakRodaTheme.colors.borderSubtle)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
