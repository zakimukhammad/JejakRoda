package com.ezlab.jejakroda.feature.service

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.R
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaLoadingSkeleton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextField
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.ServicePeriodFilter
import com.ezlab.jejakroda.domain.model.ServiceRecord
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceHistoryScreen(
    initialVehicleId: String? = null,
    showBackButton: Boolean = false,
    showTopBar: Boolean = true,
    onBackClick: () -> Unit = {},
    onAddServiceClick: (String?) -> Unit,
    onServiceClick: (String) -> Unit,
    viewModel: ServiceHistoryViewModel = koinViewModel(parameters = { parametersOf(initialVehicleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = {
                        Text(
                            text = if (showBackButton) "Buku Servis Kendaraan" else stringResource(R.string.nav_history),
                            style = MaterialTheme.typography.headlineMedium
                        )
                    },
                    navigationIcon = {
                        if (showBackButton) {
                            IconButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Kembali"
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAddServiceClick(uiState.filter.vehicleId) },
                containerColor = JejakRodaTheme.colors.brandAccent,
                contentColor = JejakRodaTheme.colors.onBrandAccent
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Catat Servis")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Pencarian
            JejakRodaTextField(
                value = uiState.filter.query,
                onValueChange = viewModel::onQueryChanged,
                label = "Cari bengkel, komponen, atau catatan...",
                showClearButton = true,
                modifier = Modifier.padding(horizontal = JejakRodaTheme.spacing.md, vertical = 4.dp)
            )

            // Filter Periode & Kendaraan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = JejakRodaTheme.spacing.md, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ServicePeriodFilter.entries.forEach { period ->
                    FilterChip(
                        selected = uiState.filter.period == period,
                        onClick = { viewModel.onPeriodFilterChanged(period) },
                        label = { Text(period.displayLabel()) }
                    )
                }
                if (uiState.vehicles.size > 1) {
                    FilterChip(
                        selected = uiState.filter.vehicleId == null,
                        onClick = { viewModel.onVehicleFilterChanged(null) },
                        label = { Text("Semua Kendaraan") }
                    )
                    uiState.vehicles.forEach { v ->
                        FilterChip(
                            selected = uiState.filter.vehicleId == v.id,
                            onClick = { viewModel.onVehicleFilterChanged(v.id) },
                            label = { Text(v.name) }
                        )
                    }
                }
            }

            // Ringkasan Total Biaya Terfilter
            if (uiState.records.isNotEmpty()) {
                JejakRodaCard(
                    modifier = Modifier.padding(horizontal = JejakRodaTheme.spacing.md, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Biaya (${uiState.records.size} servis)",
                                style = MaterialTheme.typography.labelMedium,
                                color = JejakRodaTheme.colors.textSecondary
                            )
                            Text(
                                text = Formatters.formatCurrency(uiState.totalCost, uiState.currencyCode),
                                style = MaterialTheme.typography.titleLarge,
                                color = JejakRodaTheme.colors.textPrimary
                            )
                        }
                    }
                }
            }

            when {
                uiState.isLoading -> JejakRodaLoadingSkeleton()
                uiState.records.isEmpty() -> JejakRodaEmptyState(
                    icon = Icons.Rounded.Build,
                    title = "Belum Ada Riwayat Servis",
                    description = "Catat servis berkala, ganti oli, atau perbaikan kendaraan beserta foto nota agar terdokumentasi rapi.",
                    actionText = "Catat Servis Pertama",
                    onActionClick = { onAddServiceClick(uiState.filter.vehicleId) },
                    modifier = Modifier.weight(1f)
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = JejakRodaTheme.spacing.md,
                            end = JejakRodaTheme.spacing.md,
                            top = 4.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.sm)
                    ) {
                        items(items = uiState.records, key = { it.id }) { record ->
                            ServiceRecordCard(
                                record = record,
                                vehicleName = uiState.vehicleNamesById[record.vehicleId].orEmpty(),
                                formattedDistance = Formatters.formatDistance(record.odometerKm, uiState.distanceUnit),
                                formattedCost = Formatters.formatCurrency(record.totalCost, uiState.currencyCode),
                                onClick = { onServiceClick(record.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceRecordCard(
    record: ServiceRecord,
    vehicleName: String,
    formattedDistance: String,
    formattedCost: String,
    onClick: () -> Unit
) {
    JejakRodaCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.serviceType.displayLabel(),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (vehicleName.isNotEmpty()) {
                            append(vehicleName)
                            append(" • ")
                        }
                        append(Formatters.formatShortDate(record.serviceDate))
                        append(" • ")
                        append(formattedDistance)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
            }
            Text(
                text = formattedCost,
                style = MaterialTheme.typography.titleSmall,
                color = JejakRodaTheme.colors.textPrimary
            )
        }

        if (!record.workshopName.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Bengkel: ${record.workshopName}",
                style = MaterialTheme.typography.bodySmall,
                color = JejakRodaTheme.colors.textSecondary
            )
        }

        if (record.items.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            val previewItems = record.items.joinToString(", ") { it.itemNameSnapshot }
            Text(
                text = "Pekerjaan/Komponen: $previewItems",
                style = MaterialTheme.typography.bodySmall,
                color = JejakRodaTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
