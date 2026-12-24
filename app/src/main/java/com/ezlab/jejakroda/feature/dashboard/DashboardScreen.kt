package com.ezlab.jejakroda.feature.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.R
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownMenu
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownMenuItem
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaHeroCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaLoadingSkeleton
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.VehicleType
import com.ezlab.jejakroda.feature.maintenance.MaintenanceScheduleRowCard
import com.ezlab.jejakroda.feature.service.displayLabel
import com.ezlab.jejakroda.feature.vehicle.displayLabel
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onAddVehicleClick: () -> Unit,
    onRecordOdometerClick: (String?) -> Unit,
    onRecordServiceClick: (String?) -> Unit,
    onServiceClick: (String) -> Unit,
    onScheduleClick: (String) -> Unit,
    onVehicleClick: (String) -> Unit,
    onViewRemindersClick: () -> Unit,
    viewModel: DashboardViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var scopeMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium
                    )
                },
                actions = {
                    if (uiState.vehicles.isNotEmpty()) {
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (scopeMenuExpanded) 180f else 0f,
                            animationSpec = tween(durationMillis = 200),
                            label = "dashboardScopeChevron"
                        )
                        Box(modifier = Modifier.padding(end = 12.dp)) {
                            Surface(
                                onClick = { scopeMenuExpanded = true },
                                shape = RoundedCornerShape(20.dp),
                                color = if (scopeMenuExpanded) {
                                    JejakRodaTheme.colors.brandAccentSubtle
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (scopeMenuExpanded) {
                                        JejakRodaTheme.colors.brandAccent
                                    } else {
                                        JejakRodaTheme.colors.borderSubtle
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (uiState.selectedVehicle == null) {
                                            Icons.Rounded.Garage
                                        } else {
                                            Icons.Rounded.DirectionsCar
                                        },
                                        contentDescription = null,
                                        tint = if (scopeMenuExpanded) {
                                            JejakRodaTheme.colors.onBrandAccentSubtle
                                        } else {
                                            JejakRodaTheme.colors.brandAccent
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = uiState.selectedVehicle?.name ?: "Semua",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (scopeMenuExpanded) {
                                            JejakRodaTheme.colors.onBrandAccentSubtle
                                        } else {
                                            JejakRodaTheme.colors.textPrimary
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 128.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Pilih Cakupan Kendaraan",
                                        tint = if (scopeMenuExpanded) {
                                            JejakRodaTheme.colors.onBrandAccentSubtle
                                        } else {
                                            JejakRodaTheme.colors.textSecondary
                                        },
                                        modifier = Modifier
                                            .size(18.dp)
                                            .rotate(chevronRotation)
                                    )
                                }
                            }
                            JejakRodaDropdownMenu(
                                expanded = scopeMenuExpanded,
                                onDismissRequest = { scopeMenuExpanded = false },
                                modifier = Modifier.widthIn(min = 220.dp)
                            ) {
                                JejakRodaDropdownMenuItem(
                                    text = "Semua Kendaraan",
                                    subtitle = "${uiState.vehicles.size} kendaraan aktif",
                                    leadingIcon = Icons.Rounded.Garage,
                                    selected = uiState.selectedVehicle == null,
                                    onClick = {
                                        scopeMenuExpanded = false
                                        viewModel.onSelectScope(null)
                                    }
                                )
                                uiState.vehicles.forEach { vehicle ->
                                    JejakRodaDropdownMenuItem(
                                        text = vehicle.name,
                                        subtitle = vehicle.vehicleType.displayLabel(),
                                        leadingIcon = Icons.Rounded.DirectionsCar,
                                        selected = uiState.selectedVehicle?.id == vehicle.id,
                                        onClick = {
                                            scopeMenuExpanded = false
                                            viewModel.onSelectScope(vehicle.id)
                                        }
                                    )
                                }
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
            uiState.isLoading -> JejakRodaLoadingSkeleton(modifier = Modifier.padding(padding))
            uiState.vehicles.isEmpty() -> {
                JejakRodaEmptyState(
                    icon = Icons.Rounded.DirectionsCar,
                    title = "Belum Ada Kendaraan",
                    description = "Tambahkan mobil, sepeda motor, atau sepeda pertama Anda untuk mulai mencatat kilometer dan jadwal perawatan.",
                    actionText = "Tambah Kendaraan Pertama",
                    onActionClick = onAddVehicleClick,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            }
            else -> {
                val featured = uiState.selectedVehicle ?: uiState.primaryOrFirstVehicle
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(JejakRodaTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.md)
                ) {
                    // Hero Summary Card
                    JejakRodaHeroCard {
                        Text(
                            text = if (uiState.selectedVehicle != null) {
                                "${uiState.selectedVehicle!!.vehicleType.displayLabel()} • ${uiState.selectedVehicle!!.manufactureYear}"
                            } else {
                                "${uiState.vehicles.size} Kendaraan Aktif"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = JejakRodaTheme.colors.brandAccent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (featured != null) {
                            Text(
                                text = featured.name,
                                style = MaterialTheme.typography.headlineLarge,
                                color = JejakRodaTheme.colors.onHeroContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${featured.brand} ${featured.model} • " + Formatters.formatDistance(
                                    distanceKm = featured.currentOdometerKm,
                                    unit = uiState.distanceUnit,
                                    allowDecimal = featured.vehicleType == VehicleType.BICYCLE
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // 4 Shortcut Aksi Cepat
                    Text(
                        text = "Aksi Cepat",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionButton(
                            label = "Catat KM",
                            icon = Icons.Rounded.Speed,
                            onClick = { onRecordOdometerClick(featured?.id) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionButton(
                            label = "Servis",
                            icon = Icons.Rounded.Build,
                            onClick = { onRecordServiceClick(featured?.id) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionButton(
                            label = "Tambah",
                            icon = Icons.Rounded.Add,
                            onClick = onAddVehicleClick,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionButton(
                            label = "Pengingat",
                            icon = Icons.Rounded.Notifications,
                            onClick = onViewRemindersClick,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Ringkasan Status Perawatan
                    Text(
                        text = "Ringkasan Perawatan",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusCounterCard(
                            count = uiState.overdueCount,
                            label = "Terlambat",
                            color = JejakRodaTheme.colors.statusOverdue,
                            modifier = Modifier.weight(1f)
                        )
                        StatusCounterCard(
                            count = uiState.dueCount,
                            label = "J. Tempo",
                            color = JejakRodaTheme.colors.statusDue,
                            modifier = Modifier.weight(1f)
                        )
                        StatusCounterCard(
                            count = uiState.approachingCount,
                            label = "Segera",
                            color = JejakRodaTheme.colors.statusApproaching,
                            modifier = Modifier.weight(1f)
                        )
                        StatusCounterCard(
                            count = uiState.normalCount,
                            label = "Normal",
                            color = JejakRodaTheme.colors.statusNormal,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Pengingat Terdekat (Top 3)
                    if (uiState.urgentReminders.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pengingat Terdekat",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(onClick = onViewRemindersClick) {
                                Text("Lihat Semua")
                            }
                        }
                        uiState.urgentReminders.forEach { item ->
                            MaintenanceScheduleRowCard(
                                item = item,
                                distanceUnit = uiState.distanceUnit,
                                showVehicleName = uiState.selectedVehicleId == null,
                                onClick = { onScheduleClick(item.schedule.id) }
                            )
                        }
                    }

                    // Pengeluaran Bulan Ini
                    JejakRodaCard {
                        Text(
                            text = "Pengeluaran Bulan Ini",
                            style = MaterialTheme.typography.labelMedium,
                            color = JejakRodaTheme.colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatCurrency(
                                amount = uiState.monthlyExpenseAmount,
                                currencyCode = uiState.currencyCode
                            ),
                            style = MaterialTheme.typography.headlineMedium,
                            color = JejakRodaTheme.colors.textPrimary
                        )
                    }

                    // Aktivitas Servis Terakhir
                    if (uiState.recentServices.isNotEmpty()) {
                        Text(
                            text = "Aktivitas Servis Terakhir",
                            style = MaterialTheme.typography.titleMedium
                        )
                        val namesById = uiState.vehicles.associate { it.id to it.name }
                        uiState.recentServices.forEach { srv ->
                            JejakRodaCard(onClick = { onServiceClick(srv.id) }) {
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
                                            text = "${namesById[srv.vehicleId].orEmpty()} • ${Formatters.formatShortDate(srv.serviceDate)}",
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

                    // Ringkasan Kendaraan Aktif
                    if (featured != null) {
                        JejakRodaCard(onClick = { onVehicleClick(featured.id) }) {
                            Text(
                                text = "Lihat Detail ${featured.name}",
                                style = MaterialTheme.typography.titleSmall,
                                color = JejakRodaTheme.colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Buka buku servis digital, odometer, dan komponen kendaraan ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = JejakRodaTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    JejakRodaCard(onClick = onClick, modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = JejakRodaTheme.colors.brandAccent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatusCounterCard(
    count: Int,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    JejakRodaCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = JejakRodaTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
