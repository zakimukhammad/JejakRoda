package com.ezlab.jejakroda.feature.service

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaFullScreenLoader
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaInlineBanner
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaNumberField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaSecondaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextField
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.ServiceItemType
import com.ezlab.jejakroda.domain.model.ServiceType
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceFormScreen(
    editRecordId: String?,
    initialVehicleId: String?,
    onBackClick: () -> Unit,
    onAddVehicleClick: () -> Unit,
    onSaved: (String) -> Unit,
    viewModel: ServiceFormViewModel = koinViewModel(parameters = { parametersOf(editRecordId, initialVehicleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDatePicker by remember { mutableStateOf(false) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.onAddReceiptPhoto(uri.toString()) }

    val conditionPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.onAddConditionPhoto(uri.toString()) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ServiceFormUiEffect.Saved -> onSaved(effect.serviceRecordId)
                is ServiceFormUiEffect.ShowError -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = uiState.serviceDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                JejakRodaTextButton(
                    text = "Pilih",
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            viewModel.onServiceDateChanged(picked)
                        }
                        showDatePicker = false
                    }
                )
            },
            dismissButton = {
                JejakRodaTextButton(text = "Batal", onClick = { showDatePicker = false })
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditMode) "Edit Riwayat Servis" else "Catat Servis",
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
        when {
            uiState.isLoading -> JejakRodaFullScreenLoader(modifier = Modifier.padding(padding))
            uiState.selectedVehicle == null -> JejakRodaEmptyState(
                icon = Icons.Rounded.DirectionsCar,
                title = "Belum Ada Kendaraan",
                description = "Tambahkan kendaraan terlebih dahulu sebelum mencatat riwayat servis.",
                actionText = "Tambah Kendaraan",
                onActionClick = onAddVehicleClick,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
            else -> {
                val vehicle = uiState.selectedVehicle!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(JejakRodaTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.md)
                ) {
                    JejakRodaDropdownField(
                        label = "Kendaraan",
                        selectedText = vehicle.name,
                        options = uiState.vehicles,
                        optionLabel = { it.name },
                        onOptionSelected = { viewModel.onVehicleSelected(it.id) },
                        enabled = !uiState.isEditMode
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            JejakRodaTextField(
                                value = Formatters.formatShortDate(uiState.serviceDate),
                                onValueChange = {},
                                label = "Tanggal Servis",
                                readOnly = true
                            )
                        }
                        JejakRodaSecondaryButton(
                            text = "Ubah",
                            onClick = { showDatePicker = true }
                        )
                    }

                    JejakRodaNumberField(
                        value = uiState.odometerText,
                        onValueChange = viewModel::onOdometerChanged,
                        label = "Kilometer Saat Servis *",
                        suffixText = "km",
                        errorText = uiState.odometerError
                    )

                    val inputKm = uiState.odometerText.toDoubleOrNull() ?: 0.0
                    if (inputKm > vehicle.currentOdometerKm) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = uiState.syncOdometer,
                                onCheckedChange = viewModel::onSyncOdometerChanged
                            )
                            Text(
                                text = "Perbarui odometer kendaraan (${vehicle.currentOdometerKm.toLong()} → ${inputKm.toLong()} km)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    JejakRodaDropdownField(
                        label = "Jenis Servis",
                        selectedText = uiState.serviceType.displayLabel(),
                        options = ServiceType.entries,
                        optionLabel = { it.displayLabel() },
                        onOptionSelected = viewModel::onServiceTypeChanged
                    )

                    JejakRodaTextField(
                        value = uiState.workshopName,
                        onValueChange = viewModel::onWorkshopChanged,
                        label = "Nama Bengkel (Opsional)",
                        placeholder = "Mis. Bengkel Resmi / Auto Sejahtera"
                    )

                    // Daftar Pekerjaan & Komponen Diganti
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pekerjaan & Komponen (${uiState.items.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        JejakRodaTextButton(
                            text = "+ Tambah Item",
                            onClick = viewModel::onAddItem
                        )
                    }

                    uiState.items.forEach { item ->
                        JejakRodaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.itemType.displayLabel(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = JejakRodaTheme.colors.textSecondary
                                )
                                IconButton(
                                    onClick = { viewModel.onRemoveItem(item.localId) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Hapus item",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            JejakRodaTextField(
                                value = item.name,
                                onValueChange = { viewModel.onUpdateItem(item.copy(name = it)) },
                                label = "Nama Komponen / Pekerjaan",
                                placeholder = "Mis. Oli Mesin 0W-20 / Tune Up"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                JejakRodaDropdownField(
                                    label = "Tipe",
                                    selectedText = item.itemType.displayLabel(),
                                    options = ServiceItemType.entries,
                                    optionLabel = { it.displayLabel() },
                                    onOptionSelected = { viewModel.onUpdateItem(item.copy(itemType = it)) },
                                    modifier = Modifier.weight(1f)
                                )
                                JejakRodaNumberField(
                                    value = item.costText,
                                    onValueChange = { viewModel.onUpdateItem(item.copy(costText = it)) },
                                    label = "Biaya",
                                    suffixText = "Rp",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Rincian Biaya
                    Text("Rincian Biaya", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        JejakRodaNumberField(
                            value = uiState.partsCostText,
                            onValueChange = viewModel::onPartsCostChanged,
                            label = "Biaya Komponen",
                            suffixText = "Rp",
                            errorText = uiState.costError,
                            modifier = Modifier.weight(1f)
                        )
                        JejakRodaNumberField(
                            value = uiState.laborCostText,
                            onValueChange = viewModel::onLaborCostChanged,
                            label = "Biaya Jasa",
                            suffixText = "Rp",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    JejakRodaInlineBanner(
                        message = "Total Biaya: ${Formatters.formatCurrency(uiState.computedTotalCost)} — otomatis tersinkronisasi 1:1 dengan Pengeluaran tanpa pencatatan ganda."
                    )

                    // Multi-foto Nota & Kondisi
                    Text("Lampiran Foto (Opsional)", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        JejakRodaSecondaryButton(
                            text = "+ Foto Nota",
                            onClick = {
                                receiptPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            leadingIcon = Icons.Rounded.PhotoLibrary,
                            modifier = Modifier.weight(1f)
                        )
                        JejakRodaSecondaryButton(
                            text = "+ Foto Kondisi",
                            onClick = {
                                conditionPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            leadingIcon = Icons.Rounded.Add,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val allPreviewThumbnails: List<Pair<Any, () -> Unit>> = buildList {
                        uiState.existingPhotos.forEach { photo ->
                            add(File(photo.absolutePath) to { viewModel.onRemoveExistingPhoto(photo.attachmentId) })
                        }
                        uiState.newReceiptUris.forEach { uri ->
                            add(Uri.parse(uri) to { viewModel.onRemoveNewReceiptPhoto(uri) })
                        }
                        uiState.newConditionUris.forEach { uri ->
                            add(Uri.parse(uri) to { viewModel.onRemoveNewConditionPhoto(uri) })
                        }
                    }

                    if (allPreviewThumbnails.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allPreviewThumbnails.forEach { (model, onRemove) ->
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    AsyncImage(
                                        model = model,
                                        contentDescription = "Lampiran foto",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    IconButton(
                                        onClick = onRemove,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(24.dp)
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Hapus foto",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    JejakRodaTextField(
                        value = uiState.notes,
                        onValueChange = viewModel::onNotesChanged,
                        label = "Catatan Tambahan (Opsional)",
                        singleLine = false,
                        maxLines = 4
                    )

                    JejakRodaPrimaryButton(
                        text = if (uiState.isEditMode) "Simpan Perubahan" else "Simpan Servis",
                        onClick = viewModel::onSubmit,
                        isLoading = uiState.isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.lg))
                }
            }
        }
    }
}
