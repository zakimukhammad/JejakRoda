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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaFullScreenLoader
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaInlineBanner
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaNumberField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextField
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleFormScreen(
    vehicleId: String,
    scheduleId: String?,
    onBackClick: () -> Unit,
    viewModel: ScheduleFormViewModel = koinViewModel(parameters = { parametersOf(vehicleId, scheduleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ScheduleFormUiEffect.Saved -> onBackClick()
                is ScheduleFormUiEffect.ShowError -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditMode) "Edit Jadwal Komponen" else "Tambah Komponen",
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
        if (uiState.isLoading) {
            JejakRodaFullScreenLoader(modifier = Modifier.padding(padding))
            return@Scaffold
        }

        val showKm = uiState.trackingMode == MaintenanceTrackingMode.KM_ONLY ||
            uiState.trackingMode == MaintenanceTrackingMode.KM_AND_TIME
        val showTime = uiState.trackingMode != MaintenanceTrackingMode.KM_ONLY

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(JejakRodaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.md)
        ) {
            JejakRodaTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChanged,
                label = "Nama Komponen *",
                placeholder = "Mis. Oli Mesin, Filter Udara, Busi",
                errorText = uiState.nameError
            )

            JejakRodaDropdownField(
                label = "Mode Perhitungan Jadwal",
                selectedText = uiState.trackingMode.displayLabel(),
                options = MaintenanceTrackingMode.entries,
                optionLabel = { it.displayLabel() },
                onOptionSelected = viewModel::onModeChanged
            )

            if (showKm) {
                JejakRodaNumberField(
                    value = uiState.intervalKmText,
                    onValueChange = viewModel::onIntervalKmChanged,
                    label = "Interval Kilometer *",
                    suffixText = "km",
                    errorText = uiState.intervalKmError
                )
            }

            if (showTime) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    JejakRodaNumberField(
                        value = uiState.intervalMonthsText,
                        onValueChange = viewModel::onIntervalMonthsChanged,
                        label = "Interval Bulan",
                        suffixText = "bln",
                        errorText = uiState.intervalTimeError,
                        modifier = Modifier.weight(1f)
                    )
                    JejakRodaNumberField(
                        value = uiState.intervalDaysText,
                        onValueChange = viewModel::onIntervalDaysChanged,
                        label = "Interval Hari",
                        suffixText = "hari",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            JejakRodaNumberField(
                value = uiState.lastDoneKmText,
                onValueChange = viewModel::onLastDoneKmChanged,
                label = "Kilometer Penggantian Terakhir",
                suffixText = "km"
            )

            Text(
                text = "Ambang Pengingat Lanjutan (Opsional — Kosongkan untuk Ikut Default)",
                style = MaterialTheme.typography.titleSmall,
                color = JejakRodaTheme.colors.textSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                JejakRodaNumberField(
                    value = uiState.warningPercentText,
                    onValueChange = viewModel::onWarningPercentChanged,
                    label = "Ambang %",
                    suffixText = "%",
                    modifier = Modifier.weight(1f)
                )
                JejakRodaNumberField(
                    value = uiState.reminderBeforeKmText,
                    onValueChange = viewModel::onReminderBeforeKmChanged,
                    label = "Sisa KM",
                    suffixText = "km",
                    modifier = Modifier.weight(1f)
                )
                JejakRodaNumberField(
                    value = uiState.reminderBeforeDaysText,
                    onValueChange = viewModel::onReminderBeforeDaysChanged,
                    label = "Sisa Hari",
                    suffixText = "hari",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Aktifkan Pengingat", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = uiState.isReminderEnabled,
                    onCheckedChange = viewModel::onReminderEnabledChanged
                )
            }

            JejakRodaTextField(
                value = uiState.notes,
                onValueChange = viewModel::onNotesChanged,
                label = "Catatan / Spesifikasi Suku Cadang (Opsional)",
                singleLine = false,
                maxLines = 3
            )

            JejakRodaInlineBanner(
                message = "Sesuaikan interval perawatan dengan buku manual pabrikan dan kondisi penggunaan kendaraan Anda."
            )

            JejakRodaPrimaryButton(
                text = if (uiState.isEditMode) "Simpan Perubahan" else "Simpan Jadwal",
                onClick = viewModel::onSubmit,
                isLoading = uiState.isSubmitting,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.lg))
        }
    }
}
