package com.ezlab.jejakroda.feature.checklist

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDangerDialog
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaLoadingSkeleton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaNumberField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaSecondaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextField
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.ChecklistTemplates
import com.ezlab.jejakroda.domain.model.ChecklistType
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.model.VehicleChecklist
import com.ezlab.jejakroda.domain.usecase.checklist.ChecklistDraftItem
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistScreen(
    vehicleId: String,
    onBackClick: () -> Unit,
    onRecordServiceClick: (String) -> Unit,
    viewModel: ChecklistViewModel = koinViewModel(parameters = { parametersOf(vehicleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showNewSessionDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<VehicleChecklist?>(null) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ChecklistUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    val vehicle = uiState.vehicle

    if (showNewSessionDialog && vehicle != null) {
        NewChecklistSessionDialog(
            vehicle = vehicle,
            today = uiState.today,
            onDismiss = { showNewSessionDialog = false },
            onSave = { title, type, date, odoKm, notes, items ->
                viewModel.onSaveChecklist(title, type, date, odoKm, notes, items) {
                    showNewSessionDialog = false
                }
            }
        )
    }

    deleteTarget?.let { target ->
        JejakRodaDangerDialog(
            title = "Hapus Riwayat Pemeriksaan?",
            message = "Hasil pemeriksaan \"${target.title}\" tanggal ${Formatters.formatShortDate(target.checkedDate)} akan dihapus permanen.",
            confirmText = "Hapus",
            onConfirm = {
                viewModel.onDeleteChecklist(target.id) { deleteTarget = null }
            },
            onDismiss = { deleteTarget = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Checklist Pemeriksaan",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        if (vehicle != null) {
                            Text(
                                text = vehicle.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = JejakRodaTheme.colors.textSecondary
                            )
                        }
                    }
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
        floatingActionButton = {
            if (vehicle != null) {
                FloatingActionButton(
                    onClick = { showNewSessionDialog = true },
                    containerColor = JejakRodaTheme.colors.brandAccent,
                    contentColor = JejakRodaTheme.colors.onBrandAccent
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "Mulai Pemeriksaan")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            uiState.isLoading -> JejakRodaLoadingSkeleton(modifier = Modifier.padding(padding))
            uiState.checklists.isEmpty() -> JejakRodaEmptyState(
                icon = Icons.Rounded.Checklist,
                title = "Belum Ada Riwayat Pemeriksaan",
                description = "Lakukan inspeksi rutin kendaraan (ban, rem, lampu, oli, rantai, dll.) dan catat kondisinya di sini.",
                actionText = "Mulai Pemeriksaan",
                onActionClick = { showNewSessionDialog = true },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(
                        start = JejakRodaTheme.spacing.md,
                        end = JejakRodaTheme.spacing.md,
                        top = 6.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.sm)
                ) {
                    items(uiState.checklists, key = { it.id }) { session ->
                        ChecklistHistoryCard(
                            session = session,
                            distanceUnit = uiState.distanceUnit,
                            onRecordServiceClick = { onRecordServiceClick(vehicleId) },
                            onDeleteClick = { deleteTarget = session }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistHistoryCard(
    session: VehicleChecklist,
    distanceUnit: DistanceUnit,
    onRecordServiceClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(session.needsRepairCount > 0 || session.needsCheckCount > 0) }

    JejakRodaCard(onClick = { expanded = !expanded }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = buildString {
                        append(Formatters.formatShortDate(session.checkedDate))
                        if (session.odometerKm != null) {
                            append(" • ")
                            append(Formatters.formatDistance(session.odometerKm, distanceUnit))
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ConditionCountChip(
                text = "Baik: ${session.goodCount}",
                bg = JejakRodaTheme.colors.statusNormalContainer,
                fg = JejakRodaTheme.colors.statusNormal
            )
            if (session.needsCheckCount > 0) {
                ConditionCountChip(
                    text = "Periksa: ${session.needsCheckCount}",
                    bg = JejakRodaTheme.colors.statusApproachingContainer,
                    fg = JejakRodaTheme.colors.statusApproaching
                )
            }
            if (session.needsRepairCount > 0) {
                ConditionCountChip(
                    text = "Perbaiki: ${session.needsRepairCount}",
                    bg = JejakRodaTheme.colors.statusOverdueContainer,
                    fg = JejakRodaTheme.colors.statusOverdue
                )
            }
        }

        if (expanded && session.items.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = JejakRodaTheme.colors.borderSubtle)
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                session.items.forEach { item ->
                    val (label, bg, fg) = when (item.conditionStatus) {
                        ConditionStatus.GOOD -> Triple(
                            "Baik",
                            JejakRodaTheme.colors.statusNormalContainer,
                            JejakRodaTheme.colors.statusNormal
                        )
                        ConditionStatus.NEEDS_CHECK -> Triple(
                            "Perlu Diperiksa",
                            JejakRodaTheme.colors.statusApproachingContainer,
                            JejakRodaTheme.colors.statusApproaching
                        )
                        ConditionStatus.NEEDS_REPAIR -> Triple(
                            "Perlu Diperbaiki",
                            JejakRodaTheme.colors.statusOverdueContainer,
                            JejakRodaTheme.colors.statusOverdue
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = item.itemName, style = MaterialTheme.typography.bodyMedium)
                            if (!item.notes.isNullOrBlank()) {
                                Text(
                                    text = item.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JejakRodaTheme.colors.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ConditionCountChip(text = label, bg = bg, fg = fg)
                    }
                }
            }
        }

        if (session.needsRepairCount > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            JejakRodaSecondaryButton(
                text = "Catat Servis untuk Item Perlu Diperbaiki",
                onClick = onRecordServiceClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ConditionCountChip(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = fg)
    }
}

@Composable
private fun NewChecklistSessionDialog(
    vehicle: Vehicle,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (String, ChecklistType, LocalDate, Double?, String?, List<ChecklistDraftItem>) -> Unit
) {
    var title by remember { mutableStateOf("Pemeriksaan Rutin") }
    var odometerText by remember { mutableStateOf(vehicle.currentOdometerKm.toLong().toString()) }
    var notes by remember { mutableStateOf("") }
    var customItemName by remember { mutableStateOf("") }

    val draftItems = remember(vehicle.vehicleType) {
        mutableStateListOf<ChecklistDraftItem>().apply {
            ChecklistTemplates.defaultItemsFor(vehicle.vehicleType).forEach { name ->
                add(ChecklistDraftItem(itemName = name, conditionStatus = ConditionStatus.GOOD))
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Pemeriksaan ${vehicle.name}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                JejakRodaTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Judul Pemeriksaan"
                )
                JejakRodaNumberField(
                    value = odometerText,
                    onValueChange = { odometerText = it },
                    label = "Odometer Saat Ini (Opsional)",
                    suffixText = "km"
                )

                HorizontalDivider(color = JejakRodaTheme.colors.borderSubtle)
                Text(
                    text = "Daftar Poin Pemeriksaan (${draftItems.size})",
                    style = MaterialTheme.typography.titleSmall
                )

                draftItems.forEachIndexed { index, item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.itemName,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ConditionStatus.entries.forEach { st ->
                                val shortLabel = when (st) {
                                    ConditionStatus.GOOD -> "Baik"
                                    ConditionStatus.NEEDS_CHECK -> "Periksa"
                                    ConditionStatus.NEEDS_REPAIR -> "Perbaiki"
                                }
                                FilterChip(
                                    selected = item.conditionStatus == st,
                                    onClick = {
                                        draftItems[index] = item.copy(conditionStatus = st)
                                    },
                                    label = { Text(shortLabel, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                // Tambah poin kustom
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JejakRodaTextField(
                        value = customItemName,
                        onValueChange = { customItemName = it },
                        label = "Tambah Poin Lain (Opsional)",
                        modifier = Modifier.weight(1f)
                    )
                    JejakRodaTextButton(
                        text = "+ Tambah",
                        onClick = {
                            if (customItemName.isNotBlank()) {
                                draftItems.add(ChecklistDraftItem(itemName = customItemName.trim()))
                                customItemName = ""
                            }
                        }
                    )
                }

                JejakRodaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Catatan Umum (Opsional)",
                    singleLine = false,
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            JejakRodaPrimaryButton(
                text = "Simpan Hasil",
                onClick = {
                    onSave(
                        title,
                        ChecklistType.ROUTINE,
                        today,
                        odometerText.toDoubleOrNull(),
                        notes,
                        draftItems.toList()
                    )
                }
            )
        },
        dismissButton = {
            JejakRodaTextButton(text = "Batal", onClick = onDismiss)
        }
    )
}
