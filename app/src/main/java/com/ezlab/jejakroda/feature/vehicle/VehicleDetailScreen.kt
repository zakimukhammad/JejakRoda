package com.ezlab.jejakroda.feature.vehicle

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Unarchive
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownMenu
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownMenuItem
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDangerDialog
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaErrorState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaFullScreenLoader
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaHeroCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.MaintenanceStatusBadge
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.VehicleType
import com.ezlab.jejakroda.feature.service.displayLabel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailScreen(
    vehicleId: String,
    onBackClick: () -> Unit,
    onEditClick: (String) -> Unit,
    onRecordOdometerClick: (String) -> Unit,
    onOdometerHistoryClick: (String) -> Unit,
    onComponentsClick: (String) -> Unit,
    onVehicleServicesClick: (String) -> Unit,
    onVehicleExpensesClick: (String) -> Unit = {},
    onVehicleDocumentsClick: (String) -> Unit = {},
    onVehicleChecklistClick: (String) -> Unit = {},
    onVehicleFuelClick: (String) -> Unit = {},
    onServiceDetailClick: (String) -> Unit,
    viewModel: VehicleDetailViewModel = koinViewModel(parameters = { parametersOf(vehicleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                VehicleDetailUiEffect.Deleted -> onBackClick()
                is VehicleDetailUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    val vehicle = uiState.vehicle

    if (uiState.showDeleteDialog && vehicle != null) {
        JejakRodaDangerDialog(
            title = "Hapus ${vehicle.name}?",
            message = "Seluruh data odometer, servis, jadwal perawatan, pengeluaran, dokumen, dan foto kendaraan ini akan dihapus permanen.",
            confirmText = "Hapus Permanen",
            onConfirm = viewModel::onConfirmDelete,
            onDismiss = viewModel::onDismissDelete
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = vehicle?.name ?: "Detail Kendaraan",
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
                    if (vehicle != null) {
                        IconButton(onClick = { onEditClick(vehicle.id) }) {
                            Icon(imageVector = Icons.Rounded.Edit, contentDescription = "Edit")
                        }
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(imageVector = Icons.Rounded.MoreVert, contentDescription = "Menu")
                            }
                            JejakRodaDropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier.widthIn(min = 200.dp)
                            ) {
                                if (!vehicle.isPrimary && !vehicle.isArchived) {
                                    JejakRodaDropdownMenuItem(
                                        text = "Jadikan Utama",
                                        leadingIcon = Icons.Rounded.Star,
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.onSetPrimary()
                                        }
                                    )
                                }
                                JejakRodaDropdownMenuItem(
                                    text = if (vehicle.isArchived) "Aktifkan Kembali" else "Arsipkan",
                                    leadingIcon = if (vehicle.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Inventory2,
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.onToggleArchive()
                                    }
                                )
                                JejakRodaDropdownMenuItem(
                                    text = "Hapus Permanen",
                                    leadingIcon = Icons.Rounded.DeleteOutline,
                                    isDestructive = true,
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.onRequestDelete()
                                    }
                                )
                            }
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
            vehicle == null -> JejakRodaErrorState(
                message = "Data kendaraan tidak ditemukan.",
                onRetry = onBackClick,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
            else -> {
                val showComingSoon: (String) -> Unit = { featureName ->
                    scope.launch {
                        snackbarHostState.showSnackbar("Fitur $featureName akan aktif pada tahap implementasi berikutnya.")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(JejakRodaTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.md)
                ) {
                    // Header Profil Kendaraan
                    JejakRodaHeroCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(JejakRodaTheme.colors.brandAccent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!vehicle.photoAbsolutePath.isNullOrBlank()) {
                                    AsyncImage(
                                        model = File(vehicle.photoAbsolutePath),
                                        contentDescription = vehicle.name,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = vehicle.vehicleType.icon(),
                                        contentDescription = null,
                                        tint = JejakRodaTheme.colors.brandAccent,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${vehicle.brand} ${vehicle.model}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = JejakRodaTheme.colors.onHeroContainer
                                    )
                                    if (vehicle.isPrimary) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = "Utama",
                                            tint = JejakRodaTheme.colors.brandAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append(vehicle.vehicleType.displayLabel())
                                        append(" • ")
                                        append(vehicle.manufactureYear)
                                        if (!vehicle.licensePlate.isNullOrBlank()) {
                                            append(" • ")
                                            append(vehicle.licensePlate)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                MaintenanceStatusBadge(status = uiState.worstMaintenanceStatus)
                            }
                        }
                    }

                    // Kartu Odometer
                    JejakRodaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Odometer Saat Ini",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = JejakRodaTheme.colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = Formatters.formatDistance(
                                        distanceKm = vehicle.currentOdometerKm,
                                        unit = uiState.distanceUnit,
                                        allowDecimal = vehicle.vehicleType == VehicleType.BICYCLE
                                    ),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = JejakRodaTheme.colors.textPrimary
                                )
                            }
                            JejakRodaPrimaryButton(
                                text = "Catat KM",
                                onClick = { onRecordOdometerClick(vehicle.id) }
                            )
                        }
                    }

                    // Menu Kendaraan (Grid 2 kolom)
                    Text(
                        text = "Menu Kendaraan",
                        style = MaterialTheme.typography.titleMedium
                    )

                    val menuItems = buildList {
                        add(Triple("Komponen (${uiState.componentCount})", Icons.Rounded.Build) { onComponentsClick(vehicle.id) })
                        add(Triple("Odometer", Icons.Rounded.Speed) { onOdometerHistoryClick(vehicle.id) })
                        add(Triple("Servis", Icons.Rounded.History) { onVehicleServicesClick(vehicle.id) })
                        add(Triple("Pengeluaran", Icons.Rounded.AccountBalanceWallet) { onVehicleExpensesClick(vehicle.id) })
                        add(Triple("Dokumen", Icons.Rounded.Description) { onVehicleDocumentsClick(vehicle.id) })
                        add(Triple("Checklist", Icons.Rounded.Checklist) { onVehicleChecklistClick(vehicle.id) })
                        if (vehicle.vehicleType != VehicleType.BICYCLE) {
                            add(Triple("Konsumsi BBM", Icons.Rounded.LocalGasStation) { onVehicleFuelClick(vehicle.id) })
                        }
                    }

                    menuItems.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { (label, icon, action) ->
                                VehicleFeatureTile(
                                    label = label,
                                    icon = icon,
                                    onClick = action,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Buku Servis Digital (3 Servis Terbaru)
                    if (uiState.recentServices.isNotEmpty()) {
                        Text(
                            text = "Buku Servis Digital (Terbaru)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        uiState.recentServices.forEach { srv ->
                            JejakRodaCard(onClick = { onServiceDetailClick(srv.id) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = srv.serviceType.displayLabel(),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "${Formatters.formatShortDate(srv.serviceDate)} • ${Formatters.formatDistance(srv.odometerKm, uiState.distanceUnit)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = JejakRodaTheme.colors.textSecondary
                                        )
                                    }
                                    Text(
                                        text = Formatters.formatCurrency(srv.totalCost, uiState.currencyCode),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    // Informasi Tambahan
                    if (!vehicle.vinNumber.isNullOrBlank() ||
                        !vehicle.engineNumber.isNullOrBlank() ||
                        !vehicle.notes.isNullOrBlank()
                    ) {
                        JejakRodaCard {
                            Text(
                                text = "Informasi Teknis & Catatan",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (!vehicle.vinNumber.isNullOrBlank()) {
                                InfoLine(
                                    label = if (vehicle.vehicleType == VehicleType.BICYCLE) "No. Seri Frame" else "Nomor Rangka",
                                    value = vehicle.vinNumber
                                )
                            }
                            if (!vehicle.engineNumber.isNullOrBlank() && vehicle.vehicleType != VehicleType.BICYCLE) {
                                InfoLine(label = "Nomor Mesin", value = vehicle.engineNumber)
                            }
                            if (!vehicle.notes.isNullOrBlank()) {
                                InfoLine(label = "Catatan", value = vehicle.notes)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleFeatureTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    JejakRodaCard(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = JejakRodaTheme.colors.brandAccent,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = JejakRodaTheme.colors.textPrimary
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = JejakRodaTheme.colors.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = JejakRodaTheme.colors.textPrimary
        )
    }
}
