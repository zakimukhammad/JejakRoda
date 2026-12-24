package com.ezlab.jejakroda.feature.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaBottomSheet
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaFullScreenLoader
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaInlineBanner
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaSecondaryButton
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.BackupFormat
import com.ezlab.jejakroda.domain.model.RestoreMode
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
    onBackClick: () -> Unit,
    onRestoreCompletedNavigateDashboard: (() -> Unit)? = null,
    viewModel: BackupRestoreViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupFormat.ZIP.mimeType)
    ) { uri ->
        if (uri != null) viewModel.onExportToUri(uri.toString(), BackupFormat.ZIP)
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupFormat.JSON.mimeType)
    ) { uri ->
        if (uri != null) viewModel.onExportToUri(uri.toString(), BackupFormat.JSON)
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.onInspectFile(uri.toString())
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is BackupRestoreUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
                is BackupRestoreUiEffect.RestoreCompleted -> {
                    snackbarHostState.showSnackbar(effect.message)
                    onRestoreCompletedNavigateDashboard?.invoke()
                }
            }
        }
    }

    // Bottom Sheet Pratinjau Isi Backup sebelum Restore
    uiState.restorePreview?.let { preview ->
        val summary = preview.summary
        val backupDate = Instant.ofEpochMilli(summary.exportedAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()

        JejakRodaBottomSheet(
            title = "Pratinjau Isi Backup",
            onDismiss = viewModel::onDismissRestorePreview
        ) {
            Text(
                text = "Format: ${summary.format.name} • Versi Aplikasi ${summary.appVersion} • Tanggal: ${Formatters.formatFullDate(backupDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = JejakRodaTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            JejakRodaCard {
                Text("Kendaraan: ${summary.vehicleCount}", style = MaterialTheme.typography.bodyMedium)
                Text("Catatan Odometer: ${summary.odometerLogCount}", style = MaterialTheme.typography.bodyMedium)
                Text("Riwayat Servis: ${summary.serviceRecordCount}", style = MaterialTheme.typography.bodyMedium)
                Text("Jadwal Komponen: ${summary.scheduleCount}", style = MaterialTheme.typography.bodyMedium)
                Text("Histori Penggantian: ${summary.maintenanceLogCount}", style = MaterialTheme.typography.bodyMedium)
                Text("Lampiran Foto: ${summary.mediaCount}", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Pilih Mode Pemulihan:", style = MaterialTheme.typography.titleSmall)
            RestoreModeOption(
                title = "Gabungkan Data (Merge — Direkomendasikan)",
                subtitle = "Menambahkan data baru berdasarkan UUID tanpa menghapus data lokal yang ada.",
                selected = preview.selectedMode == RestoreMode.MERGE,
                onClick = { viewModel.onSelectRestoreMode(RestoreMode.MERGE) }
            )
            RestoreModeOption(
                title = "Ganti Seluruh Data (Replace All)",
                subtitle = "Menghapus seluruh data lokal saat ini lalu menggantinya dengan isi file backup.",
                selected = preview.selectedMode == RestoreMode.REPLACE_ALL,
                onClick = { viewModel.onSelectRestoreMode(RestoreMode.REPLACE_ALL) }
            )
            Spacer(modifier = Modifier.height(14.dp))
            JejakRodaPrimaryButton(
                text = "Mulai Pemulihan Data",
                onClick = viewModel::onConfirmRestore,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup & Restore", style = MaterialTheme.typography.headlineMedium) },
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
        if (uiState.isBusy) {
            JejakRodaFullScreenLoader(
                message = uiState.busyMessage,
                modifier = Modifier.padding(padding)
            )
            return@Scaffold
        }

        val todayTag = LocalDate.now().toString()
        val lastBackupText = uiState.lastBackupTimestamp?.let { ts ->
            val date = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate()
            "Backup terakhir: ${Formatters.formatFullDate(date)} (${uiState.lastBackupFormat ?: "ZIP"})"
        } ?: "Belum pernah melakukan backup. Sangat disarankan mencadangkan data secara berkala."

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(JejakRodaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.md)
        ) {
            JejakRodaInlineBanner(
                message = "Data tersimpan 100% lokal tanpa akun. $lastBackupText",
                isWarning = uiState.lastBackupTimestamp == null
            )

            uiState.localSummary?.let { local ->
                JejakRodaCard {
                    Text("Ringkasan Data di Perangkat Ini", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${local.vehicleCount} kendaraan • ${local.odometerLogCount} odometer • ${local.serviceRecordCount} servis • ${local.scheduleCount} jadwal • ${local.mediaCount} foto",
                        style = MaterialTheme.typography.bodySmall,
                        color = JejakRodaTheme.colors.textSecondary
                    )
                }
            }

            // Ekspor Backup Lengkap ZIP
            JejakRodaCard {
                Text("Backup Lengkap (.ZIP) — Direkomendasikan", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Mencadangkan seluruh data kendaraan, riwayat servis, jadwal perawatan, preferensi, dan seluruh foto nota dilengkapi validasi SHA-256.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                JejakRodaPrimaryButton(
                    text = "Ekspor Backup ZIP",
                    onClick = { exportZipLauncher.launch("jejak_roda_backup_$todayTag.zip") },
                    leadingIcon = Icons.Rounded.FolderZip,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Ekspor Data Ringan JSON
            JejakRodaCard {
                Text("Backup Data Ringan (.JSON)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Hanya mengekspor struktur data teks & riwayat tanpa lampiran foto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                JejakRodaSecondaryButton(
                    text = "Ekspor Data JSON",
                    onClick = { exportJsonLauncher.launch("jejak_roda_data_$todayTag.json") },
                    leadingIcon = Icons.Rounded.SaveAlt,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Impor / Restore
            JejakRodaCard {
                Text("Pulihkan Data (Restore)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pilih file .zip atau .json dari penyimpanan perangkat atau cloud drive pribadi Anda. Sistem akan memvalidasi dan menampilkan pratinjau sebelum memulihkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                JejakRodaSecondaryButton(
                    text = "Pilih File Backup...",
                    onClick = { openBackupLauncher.launch(arrayOf("application/zip", "application/json", "*/*")) },
                    leadingIcon = Icons.Rounded.Restore,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun RestoreModeOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = JejakRodaTheme.colors.textSecondary
            )
        }
    }
}
