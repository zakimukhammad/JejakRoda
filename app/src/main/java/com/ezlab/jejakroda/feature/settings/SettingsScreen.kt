package com.ezlab.jejakroda.feature.settings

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.BuildConfig
import com.ezlab.jejakroda.R
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaInlineBanner
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaSecondaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextButton
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ThemeMode
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenBackupRestore: () -> Unit,
    onOpenExpenseCategories: () -> Unit = {},
    onOpenDocuments: () -> Unit = {},
    onOpenReport: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Kebijakan Privasi — Jejak Roda", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "Jejak Roda dirancang 100% offline-first tanpa login, tanpa registrasi, dan tanpa server eksternal.\n\n" +
                        "Seluruh data kendaraan, odometer, riwayat servis, jadwal perawatan, pengeluaran, dan foto nota tersimpan secara eksklusif di penyimpanan internal perangkat Anda.\n\n" +
                        "Aplikasi tidak mengirimkan data pribadi ke pihak ketiga mana pun. Anda memiliki kendali penuh untuk mencadangkan dan memulihkan data melalui fitur Backup & Restore lokal.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                JejakRodaTextButton(text = "Tutup", onClick = { showPrivacyDialog = false })
            }
        )
    }

    val prefs = uiState.preferences
    val notif = uiState.notificationSetting

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_settings),
                        style = MaterialTheme.typography.headlineMedium
                    )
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
                .verticalScroll(rememberScrollState())
                .padding(JejakRodaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.md)
        ) {
            // 1. Tampilan
            JejakRodaCard {
                Text(
                    text = stringResource(R.string.settings_appearance_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = prefs.themeMode == ThemeMode.SYSTEM,
                        onClick = { viewModel.onThemeModeSelected(ThemeMode.SYSTEM) },
                        label = { Text(stringResource(R.string.theme_system)) }
                    )
                    FilterChip(
                        selected = prefs.themeMode == ThemeMode.LIGHT,
                        onClick = { viewModel.onThemeModeSelected(ThemeMode.LIGHT) },
                        label = { Text("Terang") }
                    )
                    FilterChip(
                        selected = prefs.themeMode == ThemeMode.DARK,
                        onClick = { viewModel.onThemeModeSelected(ThemeMode.DARK) },
                        label = { Text("Gelap") }
                    )
                }
            }

            // 2. Pengaturan Notifikasi Lokal
            JejakRodaCard {
                Text("Notifikasi Lokal", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Komponen Jatuh Tempo & Terlambat",
                    subtitle = "Prioritas tinggi saat komponen mencapai atau melewati jadwal.",
                    checked = notif.enableDueOverdue,
                    onCheckedChange = { checked ->
                        viewModel.onUpdateNotificationSetting { it.copy(enableDueOverdue = checked) }
                    }
                )
                SettingToggleRow(
                    title = "Komponen Mendekati Jadwal",
                    subtitle = "Peringatan dini saat progres mencapai ambang pengingat.",
                    checked = notif.enableApproaching,
                    onCheckedChange = { checked ->
                        viewModel.onUpdateNotificationSetting { it.copy(enableApproaching = checked) }
                    }
                )
                SettingToggleRow(
                    title = "Pengingat Catat Odometer",
                    subtitle = "Mengingatkan pembaruan kilometer secara berkala.",
                    checked = notif.enableOdometerReminder,
                    onCheckedChange = { checked ->
                        viewModel.onUpdateNotificationSetting { it.copy(enableOdometerReminder = checked) }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                JejakRodaDropdownField(
                    label = "Jam Pengingat Harian",
                    selectedText = "%02d:00".format(notif.preferredHour),
                    options = listOf(7, 8, 9, 12, 17, 19, 20),
                    optionLabel = { "%02d:00".format(it) },
                    onOptionSelected = { hour ->
                        viewModel.onUpdateNotificationSetting { it.copy(preferredHour = hour, preferredMinute = 0) }
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                JejakRodaSecondaryButton(
                    text = "Evaluasi & Cek Pengingat Sekarang",
                    onClick = viewModel::onRunNotificationCheckNow,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. Satuan & Mata Uang
            JejakRodaCard {
                Text("Satuan & Mata Uang", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = prefs.distanceUnit == DistanceUnit.KM,
                        onClick = { viewModel.onDistanceUnitSelected(DistanceUnit.KM) },
                        label = { Text("Kilometer (km)") }
                    )
                    FilterChip(
                        selected = prefs.distanceUnit == DistanceUnit.MI,
                        onClick = { viewModel.onDistanceUnitSelected(DistanceUnit.MI) },
                        label = { Text("Mil (mi)") }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                JejakRodaDropdownField(
                    label = "Mata Uang",
                    selectedText = prefs.currencyCode.displayName,
                    options = CurrencyCode.entries,
                    optionLabel = { it.displayName },
                    onOptionSelected = viewModel::onCurrencySelected
                )
            }

            // 4. Pengelolaan Kategori & Dokumen
            JejakRodaCard(onClick = onOpenExpenseCategories) {
                Text("Kategori Pengeluaran", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tambah kategori kustom atau kelola arsip kategori pengeluaran kendaraan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
            }

            JejakRodaCard(onClick = onOpenDocuments) {
                Text("Dokumen & Pajak Kendaraan", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pantau masa berlaku STNK, Pajak Tahunan, dan Asuransi seluruh kendaraan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
            }

            JejakRodaCard(onClick = onOpenReport) {
                Text("Laporan & Statistik (PDF / CSV)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Lihat tren biaya perawatan, perbandingan antar kendaraan, dan ekspor laporan PDF/CSV.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
            }

            // 5. Backup & Restore
            JejakRodaCard(onClick = onOpenBackupRestore) {
                Text("Backup & Restore Data", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Cadangkan seluruh data dan foto kendaraan ke file ZIP/JSON lokal atau pulihkan di perangkat baru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
            }

            // 5. Privasi & Tentang Aplikasi
            JejakRodaInlineBanner(message = stringResource(R.string.settings_privacy_note))

            JejakRodaCard(onClick = { showPrivacyDialog = true }) {
                Text("Tentang & Kebijakan Privasi", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${stringResource(R.string.app_name)} • Versi ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ketuk untuk membaca Kebijakan Privasi Offline",
                    style = MaterialTheme.typography.labelMedium,
                    color = JejakRodaTheme.colors.brandAccent
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = JejakRodaTheme.colors.textSecondary
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
