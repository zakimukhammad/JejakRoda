package com.ezlab.jejakroda.feature.vehicle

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Unarchive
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.ezlab.jejakroda.R
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDangerDialog
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownMenu
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownMenuItem
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaLoadingSkeleton
import com.ezlab.jejakroda.core.designsystem.component.MaintenanceStatusBadge
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleType
import org.koin.androidx.compose.koinViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleListScreen(
    onAddVehicleClick: () -> Unit,
    onVehicleClick: (String) -> Unit,
    onEditVehicleClick: (String) -> Unit,
    viewModel: VehicleListViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is VehicleListUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    uiState.deleteTarget?.let { target ->
        JejakRodaDangerDialog(
            title = "Hapus ${target.name}?",
            message = "Seluruh riwayat odometer, servis, jadwal perawatan, pengeluaran, dokumen, dan foto milik kendaraan ini akan dihapus permanen. Tindakan ini tidak dapat dibatalkan.",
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
                        text = stringResource(R.string.nav_vehicles),
                        style = MaterialTheme.typography.headlineMedium
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddVehicleClick,
                containerColor = JejakRodaTheme.colors.brandAccent,
                contentColor = JejakRodaTheme.colors.onBrandAccent
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Tambah Kendaraan"
                )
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
            // Filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = JejakRodaTheme.spacing.md, vertical = JejakRodaTheme.spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.selectedTypeFilter == null,
                    onClick = { viewModel.onFilterTypeSelected(null) },
                    label = { Text("Semua") }
                )
                VehicleType.entries.forEach { type ->
                    FilterChip(
                        selected = uiState.selectedTypeFilter == type,
                        onClick = { viewModel.onFilterTypeSelected(type) },
                        label = { Text(type.displayLabel()) }
                    )
                }
                FilterChip(
                    selected = uiState.showArchived,
                    onClick = { viewModel.onToggleShowArchived(!uiState.showArchived) },
                    label = { Text("Arsip") }
                )
            }

            when {
                uiState.isLoading -> JejakRodaLoadingSkeleton()
                uiState.vehicles.isEmpty() -> {
                    val isFiltered = uiState.selectedTypeFilter != null
                    JejakRodaEmptyState(
                        icon = Icons.Rounded.DirectionsCar,
                        title = if (isFiltered) "Belum ada ${uiState.selectedTypeFilter?.displayLabel()}" else "Garasi Anda Masih Kosong",
                        description = if (isFiltered) {
                            "Tambahkan kendaraan baru atau ubah filter untuk melihat kendaraan lainnya."
                        } else {
                            "Tambahkan mobil, sepeda motor, atau sepeda pribadi untuk mulai mencatat perawatan."
                        },
                        actionText = "Tambah Kendaraan",
                        onActionClick = onAddVehicleClick,
                        modifier = Modifier.weight(1f)
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = JejakRodaTheme.spacing.md,
                            end = JejakRodaTheme.spacing.md,
                            top = JejakRodaTheme.spacing.xs,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.sm)
                    ) {
                        items(items = uiState.vehicles, key = { it.id }) { vehicle ->
                            VehicleSummaryCard(
                                vehicle = vehicle,
                                distanceUnit = uiState.distanceUnit,
                                onClick = { onVehicleClick(vehicle.id) },
                                onEdit = { onEditVehicleClick(vehicle.id) },
                                onSetPrimary = { viewModel.onSetPrimary(vehicle) },
                                onToggleArchive = { viewModel.onToggleArchive(vehicle) },
                                onDelete = { viewModel.onRequestDelete(vehicle) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleSummaryCard(
    vehicle: Vehicle,
    distanceUnit: DistanceUnit,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onSetPrimary: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    JejakRodaCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail foto atau ikon jenis kendaraan
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(JejakRodaTheme.colors.brandAccentSubtle),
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
                        contentDescription = vehicle.vehicleType.displayLabel(),
                        tint = JejakRodaTheme.colors.onBrandAccentSubtle,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(JejakRodaTheme.spacing.sm))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = vehicle.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (vehicle.isPrimary) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Kendaraan Utama",
                            tint = JejakRodaTheme.colors.brandAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "${vehicle.brand} ${vehicle.model} • ${vehicle.manufactureYear}",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = Formatters.formatDistance(
                            distanceKm = vehicle.currentOdometerKm,
                            unit = distanceUnit,
                            allowDecimal = vehicle.vehicleType == VehicleType.BICYCLE
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = JejakRodaTheme.colors.textPrimary
                    )
                    if (!vehicle.licensePlate.isNullOrBlank()) {
                        Text(
                            text = "• ${vehicle.licensePlate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = JejakRodaTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Opsi Kendaraan"
                    )
                }
                JejakRodaDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.widthIn(min = 190.dp)
                ) {
                    if (!vehicle.isPrimary && !vehicle.isArchived) {
                        JejakRodaDropdownMenuItem(
                            text = "Jadikan Utama",
                            leadingIcon = Icons.Rounded.Star,
                            onClick = {
                                menuExpanded = false
                                onSetPrimary()
                            }
                        )
                    }
                    JejakRodaDropdownMenuItem(
                        text = "Edit Kendaraan",
                        leadingIcon = Icons.Rounded.Edit,
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    JejakRodaDropdownMenuItem(
                        text = if (vehicle.isArchived) "Aktifkan Kembali" else "Arsipkan",
                        leadingIcon = if (vehicle.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Inventory2,
                        onClick = {
                            menuExpanded = false
                            onToggleArchive()
                        }
                    )
                    JejakRodaDropdownMenuItem(
                        text = "Hapus",
                        leadingIcon = Icons.Rounded.DeleteOutline,
                        isDestructive = true,
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (vehicle.isArchived) "${vehicle.vehicleType.displayLabel()} • Diarsipkan" else vehicle.vehicleType.displayLabel(),
                style = MaterialTheme.typography.labelSmall,
                color = JejakRodaTheme.colors.textSecondary
            )
            MaintenanceStatusBadge(status = MaintenanceStatus.NORMAL)
        }
    }
}
