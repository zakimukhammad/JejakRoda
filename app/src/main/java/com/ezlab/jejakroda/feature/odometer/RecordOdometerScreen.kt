package com.ezlab.jejakroda.feature.odometer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaBottomSheet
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
import com.ezlab.jejakroda.core.media.InternalMediaStorage
import com.ezlab.jejakroda.domain.model.OdometerInputMode
import com.ezlab.jejakroda.domain.model.VehicleType
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordOdometerScreen(
    vehicleId: String?,
    onBackClick: () -> Unit,
    onAddVehicleClick: () -> Unit,
    onOpenHistory: (String) -> Unit,
    viewModel: RecordOdometerViewModel = koinViewModel(parameters = { parametersOf(vehicleId) }),
    mediaStorage: InternalMediaStorage = koinInject()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.onPhotoSelected(uri.toString())
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) viewModel.onPhotoSelected(captured.toString())
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is RecordOdometerUiEffect.Saved -> onBackClick()
                is RecordOdometerUiEffect.OpenHistoryForCorrection -> onOpenHistory(effect.vehicleId)
                is RecordOdometerUiEffect.ShowError -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    if (uiState.showLowerValueSheet) {
        JejakRodaBottomSheet(
            title = "Kilometer Lebih Rendah dari Sebelumnya",
            onDismiss = viewModel::onDismissLowerValueSheet
        ) {
            Text(
                text = uiState.fieldError ?: "Angka odometer baru lebih rendah daripada catatan terakhir.",
                style = MaterialTheme.typography.bodyMedium,
                color = JejakRodaTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            JejakRodaPrimaryButton(
                text = "Perbaiki Angka Input",
                onClick = viewModel::onDismissLowerValueSheet,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            JejakRodaSecondaryButton(
                text = "Koreksi Catatan Lama di Histori",
                onClick = viewModel::onOpenHistoryForCorrection,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            JejakRodaSecondaryButton(
                text = "Catat Reset / Ganti Speedometer",
                onClick = { viewModel.onToggleResetMode(true) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isResetMode) "Reset / Ganti Odometer" else "Catat Kilometer",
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
                description = "Tambahkan kendaraan terlebih dahulu untuk mulai mencatat kilometer.",
                actionText = "Tambah Kendaraan",
                onActionClick = onAddVehicleClick,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
            else -> {
                val vehicle = uiState.selectedVehicle!!
                val isBicycle = vehicle.vehicleType == VehicleType.BICYCLE
                val formattedLastKm = Formatters.formatDistance(
                    distanceKm = vehicle.currentOdometerKm,
                    unit = uiState.distanceUnit,
                    allowDecimal = isBicycle
                )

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
                        selectedText = "${vehicle.name} ($formattedLastKm)",
                        options = uiState.vehicles,
                        optionLabel = { "${it.name} (${Formatters.formatDistance(it.currentOdometerKm, uiState.distanceUnit, it.vehicleType == VehicleType.BICYCLE)})" },
                        onOptionSelected = { viewModel.onVehicleSelected(it.id) }
                    )

                    if (uiState.isResetMode) {
                        JejakRodaInlineBanner(
                            message = "Mode Reset / Ganti Speedometer menjaga total jarak tempuh kumulatif tetap berlanjut agar jadwal perawatan komponen tidak rusak.",
                            isWarning = true
                        )
                        JejakRodaNumberField(
                            value = uiState.previousPanelText,
                            onValueChange = viewModel::onPreviousPanelTextChanged,
                            label = "Angka Akhir Panel Lama (Opsional)",
                            allowDecimal = isBicycle,
                            suffixText = "km",
                            supportingText = "Kosongkan jika sama dengan catatan terakhir ($formattedLastKm)"
                        )
                        JejakRodaNumberField(
                            value = uiState.newPanelStartText,
                            onValueChange = viewModel::onNewPanelStartTextChanged,
                            label = "Angka Awal Panel Baru *",
                            allowDecimal = isBicycle,
                            suffixText = "km",
                            errorText = uiState.fieldError,
                            supportingText = "Biasanya 0 km untuk speedometer baru/direset"
                        )
                    } else {
                        if (isBicycle) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = uiState.inputMode == OdometerInputMode.TOTAL_KM,
                                    onClick = { viewModel.onInputModeChanged(OdometerInputMode.TOTAL_KM) },
                                    label = { Text("Total KM") }
                                )
                                FilterChip(
                                    selected = uiState.inputMode == OdometerInputMode.ADD_DISTANCE,
                                    onClick = { viewModel.onInputModeChanged(OdometerInputMode.ADD_DISTANCE) },
                                    label = { Text("+ Tambah Jarak") }
                                )
                            }
                        }

                        val parsed = uiState.odometerText.replace(',', '.').toDoubleOrNull()
                        val supportingPreview = when {
                            parsed == null -> "Terakhir tercatat: $formattedLastKm"
                            isBicycle && uiState.inputMode == OdometerInputMode.ADD_DISTANCE && parsed > 0 ->
                                "Total baru: ${Formatters.formatDistance(vehicle.currentOdometerKm + parsed, uiState.distanceUnit, true)}"
                            parsed >= vehicle.currentOdometerKm ->
                                "Selisih: +${Formatters.formatDistance(parsed - vehicle.currentOdometerKm, uiState.distanceUnit, isBicycle)}"
                            else -> "Terakhir tercatat: $formattedLastKm"
                        }

                        JejakRodaNumberField(
                            value = uiState.odometerText,
                            onValueChange = viewModel::onOdometerTextChanged,
                            label = if (isBicycle && uiState.inputMode == OdometerInputMode.ADD_DISTANCE) {
                                "Jarak Perjalanan Tambahan *"
                            } else {
                                "Kilometer Saat Ini *"
                            },
                            allowDecimal = isBicycle,
                            suffixText = "km",
                            supportingText = supportingPreview,
                            errorText = uiState.fieldError
                        )

                        // Foto Odometer opsional
                        Text(
                            text = "Foto Odometer (Opsional)",
                            style = MaterialTheme.typography.titleSmall,
                            color = JejakRodaTheme.colors.textSecondary
                        )
                        if (uiState.selectedPhotoUri != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                AsyncImage(
                                    model = Uri.parse(uiState.selectedPhotoUri),
                                    contentDescription = "Foto Odometer",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                IconButton(
                                    onClick = viewModel::onRemovePhoto,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus foto",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            JejakRodaSecondaryButton(
                                text = "Galeri",
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                leadingIcon = Icons.Rounded.PhotoLibrary,
                                modifier = Modifier.weight(1f)
                            )
                            JejakRodaSecondaryButton(
                                text = "Kamera",
                                onClick = {
                                    val uri = mediaStorage.createTempCameraUri()
                                    pendingCameraUri = uri
                                    cameraLauncher.launch(uri)
                                },
                                leadingIcon = Icons.Rounded.CameraAlt,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    JejakRodaTextField(
                        value = uiState.notes,
                        onValueChange = viewModel::onNotesChanged,
                        label = "Catatan (Opsional)",
                        placeholder = if (uiState.isResetMode) "Mis. Ganti panel speedometer baru" else "Mis. Pulang perjalanan luar kota",
                        singleLine = false,
                        maxLines = 3
                    )

                    JejakRodaTextButton(
                        text = if (uiState.isResetMode) {
                            "Kembali ke Pencatatan Biasa"
                        } else {
                            "Odometer direset atau speedometer diganti?"
                        },
                        onClick = { viewModel.onToggleResetMode(!uiState.isResetMode) }
                    )

                    JejakRodaPrimaryButton(
                        text = if (uiState.isResetMode) "Simpan Reset Odometer" else "Simpan Kilometer",
                        onClick = viewModel::onSubmit,
                        isLoading = uiState.isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
