package com.ezlab.jejakroda.feature.service

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDangerDialog
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaErrorState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaFullScreenLoader
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaHeroCard
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceDetailScreen(
    serviceRecordId: String,
    onBackClick: () -> Unit,
    onEditClick: (String) -> Unit,
    viewModel: ServiceDetailViewModel = koinViewModel(parameters = { parametersOf(serviceRecordId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var zoomedPhotoPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ServiceDetailUiEffect.Deleted -> onBackClick()
                is ServiceDetailUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    if (uiState.showDeleteDialog) {
        JejakRodaDangerDialog(
            title = "Hapus Riwayat Servis?",
            message = "Riwayat servis beserta foto nota dan catatan pengeluaran tertaut akan dihapus secara permanen.",
            confirmText = "Hapus",
            onConfirm = viewModel::onConfirmDelete,
            onDismiss = viewModel::onDismissDelete
        )
    }

    zoomedPhotoPath?.let { path ->
        Dialog(
            onDismissRequest = { zoomedPhotoPath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { zoomedPhotoPath = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = File(path),
                    contentDescription = "Foto diperbesar",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.Fit
                )
                IconButton(
                    onClick = { zoomedPhotoPath = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup",
                        tint = Color.White
                    )
                }
            }
        }
    }

    val record = uiState.record

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Servis", style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    if (record != null) {
                        IconButton(onClick = { onEditClick(record.id) }) {
                            Icon(imageVector = Icons.Rounded.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = viewModel::onRequestDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus",
                                tint = MaterialTheme.colorScheme.error
                            )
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
            record == null -> JejakRodaErrorState(
                message = "Data riwayat servis tidak ditemukan.",
                onRetry = onBackClick,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(JejakRodaTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.md)
                ) {
                    JejakRodaHeroCard {
                        Text(
                            text = record.serviceType.displayLabel(),
                            style = MaterialTheme.typography.labelLarge,
                            color = JejakRodaTheme.colors.brandAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatCurrency(record.totalCost, uiState.currencyCode),
                            style = MaterialTheme.typography.displaySmall,
                            color = JejakRodaTheme.colors.onHeroContainer
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = buildString {
                                uiState.vehicle?.let {
                                    append(it.name)
                                    append(" • ")
                                }
                                append(Formatters.formatFullDate(record.serviceDate))
                                append(" • ")
                                append(Formatters.formatDistance(record.odometerKm, uiState.distanceUnit))
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.85f)
                        )
                        if (!record.workshopName.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Bengkel: ${record.workshopName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = JejakRodaTheme.colors.onHeroContainer.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // Daftar Pekerjaan & Komponen
                    if (record.items.isNotEmpty()) {
                        JejakRodaCard {
                            Text(
                                text = "Pekerjaan & Komponen Diganti (${record.items.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            record.items.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.itemNameSnapshot,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = item.itemType.displayLabel() +
                                                (item.notes?.let { " • $it" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = JejakRodaTheme.colors.textSecondary
                                        )
                                    }
                                    if (item.subtotalCost > 0.0) {
                                        Text(
                                            text = Formatters.formatCurrency(item.subtotalCost, uiState.currencyCode),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                                if (idx < record.items.lastIndex) {
                                    HorizontalDivider(color = JejakRodaTheme.colors.borderSubtle)
                                }
                            }
                        }
                    }

                    // Rincian Biaya
                    JejakRodaCard {
                        Text("Rincian Biaya", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        CostRow("Biaya Komponen", Formatters.formatCurrency(record.partsCost, uiState.currencyCode))
                        CostRow("Biaya Jasa", Formatters.formatCurrency(record.laborCost, uiState.currencyCode))
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = JejakRodaTheme.colors.borderSubtle
                        )
                        CostRow(
                            "Total Biaya",
                            Formatters.formatCurrency(record.totalCost, uiState.currencyCode),
                            emphasized = true
                        )
                    }

                    // Lampiran Foto
                    val receipts = record.photos.filter { it.ownerType == MediaOwnerType.SERVICE_RECEIPT }
                    val conditions = record.photos.filter { it.ownerType == MediaOwnerType.SERVICE_CONDITION }
                    if (receipts.isNotEmpty() || conditions.isNotEmpty()) {
                        JejakRodaCard {
                            if (receipts.isNotEmpty()) {
                                Text("Foto Nota (${receipts.size})", style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                PhotoStrip(
                                    paths = receipts.map { it.absolutePath },
                                    onPhotoClick = { zoomedPhotoPath = it }
                                )
                            }
                            if (conditions.isNotEmpty()) {
                                if (receipts.isNotEmpty()) Spacer(modifier = Modifier.height(12.dp))
                                Text("Foto Kondisi (${conditions.size})", style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                PhotoStrip(
                                    paths = conditions.map { it.absolutePath },
                                    onPhotoClick = { zoomedPhotoPath = it }
                                )
                            }
                        }
                    }

                    if (!record.notes.isNullOrBlank()) {
                        JejakRodaCard {
                            Text("Catatan Tambahan", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = record.notes,
                                style = MaterialTheme.typography.bodyMedium,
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
private fun CostRow(label: String, value: String, emphasized: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (emphasized) JejakRodaTheme.colors.textPrimary else JejakRodaTheme.colors.textSecondary
        )
        Text(
            text = value,
            style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = JejakRodaTheme.colors.textPrimary
        )
    }
}

@Composable
private fun PhotoStrip(
    paths: List<String>,
    onPhotoClick: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        paths.forEach { path ->
            AsyncImage(
                model = File(path),
                contentDescription = "Lampiran foto servis",
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPhotoClick(path) },
                contentScale = ContentScale.Crop
            )
        }
    }
}
