package com.ezlab.jejakroda.feature.vehicle

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaFullScreenLoader
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaInlineBanner
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaNumberField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaSecondaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextField
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.core.media.InternalMediaStorage
import com.ezlab.jejakroda.domain.model.VehicleType
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf
import java.io.File

@Composable
fun VehicleFormScreen(
    vehicleId: String?,
    onBackClick: () -> Unit,
    onSaved: (String) -> Unit,
    viewModel: VehicleFormViewModel = koinViewModel(parameters = { parametersOf(vehicleId) }),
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
        if (success && captured != null) {
            viewModel.onPhotoSelected(captured.toString())
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is VehicleFormUiEffect.Saved -> onSaved(effect.vehicleId)
                is VehicleFormUiEffect.ShowError -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    VehicleFormScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBackClick = onBackClick,
        onVehicleTypeChanged = viewModel::onVehicleTypeChanged,
        onNameChanged = viewModel::onNameChanged,
        onBrandChanged = viewModel::onBrandChanged,
        onModelChanged = viewModel::onModelChanged,
        onYearChanged = viewModel::onYearChanged,
        onLicensePlateChanged = viewModel::onLicensePlateChanged,
        onVinChanged = viewModel::onVinChanged,
        onEngineNumberChanged = viewModel::onEngineNumberChanged,
        onInitialOdometerChanged = viewModel::onInitialOdometerChanged,
        onNotesChanged = viewModel::onNotesChanged,
        onIsPrimaryChanged = viewModel::onIsPrimaryChanged,
        onPickGallery = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onTakePhoto = {
            val uri = mediaStorage.createTempCameraUri()
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        },
        onRemovePhoto = viewModel::onRemovePhoto,
        onSubmit = viewModel::onSubmit
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleFormScreenContent(
    uiState: VehicleFormUiState,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onVehicleTypeChanged: (VehicleType) -> Unit,
    onNameChanged: (String) -> Unit,
    onBrandChanged: (String) -> Unit,
    onModelChanged: (String) -> Unit,
    onYearChanged: (String) -> Unit,
    onLicensePlateChanged: (String) -> Unit,
    onVinChanged: (String) -> Unit,
    onEngineNumberChanged: (String) -> Unit,
    onInitialOdometerChanged: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onIsPrimaryChanged: (Boolean) -> Unit,
    onPickGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSubmit: () -> Unit
) {
    val isBicycle = uiState.vehicleType == VehicleType.BICYCLE

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditMode) "Edit Kendaraan" else "Tambah Kendaraan",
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
        if (uiState.isLoadingExisting) {
            JejakRodaFullScreenLoader(modifier = Modifier.padding(padding))
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(JejakRodaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.md)
        ) {
            // Jenis Kendaraan
            Text(
                text = "Jenis Kendaraan",
                style = MaterialTheme.typography.titleSmall,
                color = JejakRodaTheme.colors.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VehicleType.entries.forEach { type ->
                    val selected = uiState.vehicleType == type
                    Card(
                        onClick = { onVehicleTypeChanged(type) },
                        enabled = !uiState.isEditMode,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) JejakRodaTheme.colors.brandAccent else JejakRodaTheme.colors.borderSubtle
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) {
                                JejakRodaTheme.colors.brandAccentSubtle
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = type.icon(),
                                contentDescription = type.displayLabel(),
                                tint = if (selected) JejakRodaTheme.colors.onBrandAccentSubtle else JejakRodaTheme.colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = type.displayLabel(),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) JejakRodaTheme.colors.onBrandAccentSubtle else JejakRodaTheme.colors.textPrimary
                            )
                        }
                    }
                }
            }

            // Foto Kendaraan
            val photoModel: Any? = uiState.selectedPhotoUri?.let(Uri::parse)
                ?: uiState.existingPhotoPath?.let(::File)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Foto Kendaraan (Opsional)",
                    style = MaterialTheme.typography.titleSmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
                if (photoModel != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        AsyncImage(
                            model = photoModel,
                            contentDescription = "Foto kendaraan",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = onRemovePhoto,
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
                        onClick = onPickGallery,
                        leadingIcon = Icons.Rounded.PhotoLibrary,
                        modifier = Modifier.weight(1f)
                    )
                    JejakRodaSecondaryButton(
                        text = "Kamera",
                        onClick = onTakePhoto,
                        leadingIcon = Icons.Rounded.CameraAlt,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Identitas Utama
            JejakRodaTextField(
                value = uiState.name,
                onValueChange = onNameChanged,
                label = "Nama Kendaraan *",
                placeholder = if (isBicycle) "Mis. Polygon Roadbike" else "Mis. Avanza Keluarga",
                errorText = uiState.nameError
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                JejakRodaTextField(
                    value = uiState.brand,
                    onValueChange = onBrandChanged,
                    label = "Merek *",
                    placeholder = if (isBicycle) "Polygon" else "Toyota",
                    errorText = uiState.brandError,
                    modifier = Modifier.weight(1f)
                )
                JejakRodaTextField(
                    value = uiState.model,
                    onValueChange = onModelChanged,
                    label = "Model / Tipe *",
                    placeholder = if (isBicycle) "Strattos S4" else "Avanza G",
                    errorText = uiState.modelError,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                JejakRodaNumberField(
                    value = uiState.yearText,
                    onValueChange = onYearChanged,
                    label = "Tahun *",
                    errorText = uiState.yearError,
                    modifier = Modifier.weight(1f)
                )
                if (!uiState.isEditMode) {
                    JejakRodaNumberField(
                        value = uiState.initialOdometerText,
                        onValueChange = onInitialOdometerChanged,
                        label = "KM Awal *",
                        allowDecimal = isBicycle,
                        suffixText = "km",
                        errorText = uiState.odometerError,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Field khusus kendaraan bermotor (disembunyikan untuk Sepeda)
            if (!isBicycle) {
                JejakRodaTextField(
                    value = uiState.licensePlate,
                    onValueChange = onLicensePlateChanged,
                    label = "Nomor Polisi (Opsional)",
                    placeholder = "Mis. B 1234 XYZ"
                )
                JejakRodaTextField(
                    value = uiState.engineNumber,
                    onValueChange = onEngineNumberChanged,
                    label = "Nomor Mesin (Opsional)"
                )
            }

            JejakRodaTextField(
                value = uiState.vinNumber,
                onValueChange = onVinChanged,
                label = if (isBicycle) "Nomor Seri Frame (Opsional)" else "Nomor Rangka (Opsional)"
            )

            JejakRodaTextField(
                value = uiState.notes,
                onValueChange = onNotesChanged,
                label = "Catatan Tambahan (Opsional)",
                singleLine = false,
                maxLines = 4
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Jadikan Kendaraan Utama",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Ditampilkan di posisi teratas pada Beranda dan Daftar Kendaraan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JejakRodaTheme.colors.textSecondary
                    )
                }
                Switch(
                    checked = uiState.isPrimary,
                    onCheckedChange = onIsPrimaryChanged
                )
            }

            if (!uiState.isEditMode) {
                JejakRodaInlineBanner(
                    message = "Jadwal perawatan mengacu pada buku manual atau rekomendasi pabrikan kendaraan Anda dan dapat disesuaikan sepenuhnya."
                )
            }

            JejakRodaPrimaryButton(
                text = if (uiState.isEditMode) "Simpan Perubahan" else "Simpan Kendaraan",
                onClick = onSubmit,
                isLoading = uiState.isSubmitting,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.lg))
        }
    }
}
