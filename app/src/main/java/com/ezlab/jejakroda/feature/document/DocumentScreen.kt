package com.ezlab.jejakroda.feature.document

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.ezlab.jejakroda.core.common.Formatters
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDangerDialog
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaDropdownField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaLoadingSkeleton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaNumberField
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaSecondaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextField
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DocumentExpiryStatus
import com.ezlab.jejakroda.domain.model.DocumentType
import com.ezlab.jejakroda.domain.model.EvaluatedVehicleDocument
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.Vehicle
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentScreen(
    initialVehicleId: String? = null,
    onBackClick: () -> Unit,
    onAddVehicleClick: () -> Unit = {},
    viewModel: DocumentViewModel = koinViewModel(parameters = { parametersOf(initialVehicleId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val mediaRoot = remember(context) { File(context.filesDir, "media") }

    var showFormDialog by remember { mutableStateOf(false) }
    var editingDoc by remember { mutableStateOf<EvaluatedVehicleDocument?>(null) }
    var renewTarget by remember { mutableStateOf<EvaluatedVehicleDocument?>(null) }
    var deleteTarget by remember { mutableStateOf<EvaluatedVehicleDocument?>(null) }
    var previewPhotoFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is DocumentUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    if (showFormDialog) {
        DocumentFormDialog(
            editing = editingDoc,
            vehicles = uiState.vehicles,
            lockedVehicleId = uiState.lockedVehicleId ?: uiState.selectedVehicleId,
            today = uiState.today,
            mediaRoot = mediaRoot,
            onDismiss = {
                showFormDialog = false
                editingDoc = null
            },
            onSave = { vehicleId, type, title, docNumber, issueDate, expiryDate, reminderDays, reminderEnabled, estCost, notes, newUris, removedIds ->
                viewModel.onSaveDocument(
                    existingId = editingDoc?.document?.id,
                    vehicleId = vehicleId,
                    documentType = type,
                    title = title,
                    documentNumber = docNumber,
                    issueDate = issueDate,
                    expiryDate = expiryDate,
                    reminderDaysBefore = reminderDays,
                    isReminderEnabled = reminderEnabled,
                    estimatedCost = estCost,
                    notes = notes,
                    newPhotoUris = newUris,
                    removedAttachmentIds = removedIds
                ) {
                    showFormDialog = false
                    editingDoc = null
                }
            }
        )
    }

    renewTarget?.let { target ->
        RenewDocumentDialog(
            item = target,
            today = uiState.today,
            onDismiss = { renewTarget = null },
            onConfirm = { newIssue, newExpiry, cost, recordExpense, notes ->
                viewModel.onRenewDocument(
                    documentId = target.document.id,
                    newIssueDate = newIssue,
                    newExpiryDate = newExpiry,
                    renewalCost = cost,
                    recordExpense = recordExpense,
                    notes = notes
                ) {
                    renewTarget = null
                }
            }
        )
    }

    deleteTarget?.let { target ->
        JejakRodaDangerDialog(
            title = "Hapus Dokumen?",
            message = "Dokumen \"${target.document.title}\" beserta foto lampirannya akan dihapus permanen. Histori pengeluaran yang sudah dicatat tetap aman.",
            confirmText = "Hapus",
            onConfirm = {
                viewModel.onDeleteDocument(target.document.id) {
                    deleteTarget = null
                }
            },
            onDismiss = { deleteTarget = null }
        )
    }

    previewPhotoFile?.let { file ->
        Dialog(
            onDismissRequest = { previewPhotoFile = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { previewPhotoFile = null }
            ) {
                AsyncImage(
                    model = file,
                    contentDescription = "Lampiran Dokumen",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { previewPhotoFile = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Dokumen Kendaraan",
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
        floatingActionButton = {
            if (uiState.vehicles.isNotEmpty()) {
                FloatingActionButton(
                    onClick = {
                        editingDoc = null
                        showFormDialog = true
                    },
                    containerColor = JejakRodaTheme.colors.brandAccent,
                    contentColor = JejakRodaTheme.colors.onBrandAccent
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "Tambah Dokumen")
                }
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
            if (uiState.lockedVehicleId == null && uiState.vehicles.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = JejakRodaTheme.spacing.md, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedVehicleId == null,
                        onClick = { viewModel.onVehicleFilterSelected(null) },
                        label = { Text("Semua Kendaraan") }
                    )
                    uiState.vehicles.forEach { v ->
                        FilterChip(
                            selected = uiState.selectedVehicleId == v.id,
                            onClick = { viewModel.onVehicleFilterSelected(v.id) },
                            label = { Text(v.name) }
                        )
                    }
                }
            }

            when {
                uiState.isLoading -> JejakRodaLoadingSkeleton()
                uiState.vehicles.isEmpty() -> JejakRodaEmptyState(
                    icon = Icons.Rounded.Description,
                    title = "Belum Ada Kendaraan",
                    description = "Tambahkan kendaraan terlebih dahulu untuk menyimpan informasi STNK, Pajak, dan Asuransi.",
                    actionText = "Tambah Kendaraan",
                    onActionClick = onAddVehicleClick,
                    modifier = Modifier.weight(1f)
                )
                uiState.documents.isEmpty() -> JejakRodaEmptyState(
                    icon = Icons.Rounded.Description,
                    title = "Belum Ada Dokumen",
                    description = "Simpan masa berlaku STNK, Pajak Tahunan, Asuransi, atau dokumen kendaraan lainnya agar tidak telat perpanjang.",
                    actionText = "Tambah Dokumen",
                    onActionClick = {
                        editingDoc = null
                        showFormDialog = true
                    },
                    modifier = Modifier.weight(1f)
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = JejakRodaTheme.spacing.md,
                            end = JejakRodaTheme.spacing.md,
                            top = 6.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.sm)
                    ) {
                        item(key = "doc-summary-strip") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DocSummaryPill(
                                    label = "Aktif",
                                    count = uiState.activeCount,
                                    bg = JejakRodaTheme.colors.statusNormalContainer,
                                    fg = JejakRodaTheme.colors.statusNormal,
                                    modifier = Modifier.weight(1f)
                                )
                                DocSummaryPill(
                                    label = "Segera Habis",
                                    count = uiState.expiringCount,
                                    bg = JejakRodaTheme.colors.statusApproachingContainer,
                                    fg = JejakRodaTheme.colors.statusApproaching,
                                    modifier = Modifier.weight(1f)
                                )
                                DocSummaryPill(
                                    label = "Kedaluwarsa",
                                    count = uiState.expiredCount,
                                    bg = JejakRodaTheme.colors.statusOverdueContainer,
                                    fg = JejakRodaTheme.colors.statusOverdue,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        items(uiState.documents, key = { it.document.id }) { item ->
                            DocumentCard(
                                item = item,
                                currencyCode = uiState.currencyCode,
                                showVehicleName = uiState.lockedVehicleId == null && uiState.selectedVehicleId == null,
                                mediaRoot = mediaRoot,
                                onPhotoClick = { previewPhotoFile = it },
                                onRenewClick = { renewTarget = item },
                                onEditClick = {
                                    editingDoc = item
                                    showFormDialog = true
                                },
                                onDeleteClick = { deleteTarget = item }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocSummaryPill(
    label: String,
    count: Int,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = fg
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg
        )
    }
}

@Composable
private fun DocumentCard(
    item: EvaluatedVehicleDocument,
    currencyCode: CurrencyCode,
    showVehicleName: Boolean,
    mediaRoot: File,
    onPhotoClick: (File) -> Unit,
    onRenewClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val doc = item.document
    val (statusLabel, badgeBg, badgeFg) = when (item.evaluation.status) {
        DocumentExpiryStatus.ACTIVE -> Triple(
            "Aktif (${item.evaluation.remainingDays} hr)",
            JejakRodaTheme.colors.statusNormalContainer,
            JejakRodaTheme.colors.statusNormal
        )
        DocumentExpiryStatus.EXPIRING_SOON -> Triple(
            "Segera Habis (${item.evaluation.remainingDays} hr)",
            JejakRodaTheme.colors.statusApproachingContainer,
            JejakRodaTheme.colors.statusApproaching
        )
        DocumentExpiryStatus.DUE_TODAY -> Triple(
            "Jatuh Tempo Hari Ini",
            JejakRodaTheme.colors.statusDueContainer,
            JejakRodaTheme.colors.statusDue
        )
        DocumentExpiryStatus.EXPIRED -> Triple(
            "Kedaluwarsa ${abs(item.evaluation.remainingDays)} hr",
            JejakRodaTheme.colors.statusOverdueContainer,
            JejakRodaTheme.colors.statusOverdue
        )
    }

    JejakRodaCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(JejakRodaTheme.colors.brandAccentSubtle)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = doc.documentType.displayLabel(),
                            style = MaterialTheme.typography.labelSmall,
                            color = JejakRodaTheme.colors.onBrandAccentSubtle
                        )
                    }
                    if (showVehicleName) {
                        Text(
                            text = item.vehicle.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = JejakRodaTheme.colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleMedium
                )
                if (!doc.documentNumber.isNullOrBlank()) {
                    Text(
                        text = "No: ${doc.documentNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = JejakRodaTheme.colors.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeFg
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Berlaku Sampai",
                    style = MaterialTheme.typography.labelSmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
                Text(
                    text = Formatters.formatShortDate(doc.expiryDate),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            if (doc.estimatedCost != null && doc.estimatedCost > 0.0) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Estimasi Biaya",
                        style = MaterialTheme.typography.labelSmall,
                        color = JejakRodaTheme.colors.textSecondary
                    )
                    Text(
                        text = Formatters.formatCurrency(doc.estimatedCost, currencyCode),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }

        if (!doc.notes.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = doc.notes,
                style = MaterialTheme.typography.bodySmall,
                color = JejakRodaTheme.colors.textSecondary
            )
        }

        if (item.attachments.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item.attachments.forEach { att ->
                    val file = File(mediaRoot, att.relativePath)
                    AsyncImage(
                        model = file,
                        contentDescription = "Foto Dokumen",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPhotoClick(file) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            JejakRodaTextButton(text = "Perpanjang", onClick = onRenewClick)
            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit Dokumen",
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus Dokumen",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocumentFormDialog(
    editing: EvaluatedVehicleDocument?,
    vehicles: List<Vehicle>,
    lockedVehicleId: String?,
    today: LocalDate,
    mediaRoot: File,
    onDismiss: () -> Unit,
    onSave: (
        String, DocumentType, String, String?, LocalDate?, LocalDate,
        Int, Boolean, Double?, String?, List<String>, List<String>
    ) -> Unit
) {
    val existingDoc = editing?.document
    var selectedVehicleId by remember {
        mutableStateOf(existingDoc?.vehicleId ?: lockedVehicleId ?: vehicles.firstOrNull()?.id.orEmpty())
    }
    var docType by remember { mutableStateOf(existingDoc?.documentType ?: DocumentType.VEHICLE_TAX) }
    var title by remember { mutableStateOf(existingDoc?.title ?: "Pajak Tahunan Kendaraan") }
    var docNumber by remember { mutableStateOf(existingDoc?.documentNumber.orEmpty()) }
    var issueDate by remember { mutableStateOf(existingDoc?.issueDate) }
    var expiryDate by remember { mutableStateOf(existingDoc?.expiryDate ?: today.plusYears(1)) }
    var reminderDaysText by remember { mutableStateOf((existingDoc?.reminderDaysBefore ?: 30).toString()) }
    var reminderEnabled by remember { mutableStateOf(existingDoc?.isReminderEnabled ?: true) }
    var costText by remember {
        mutableStateOf(existingDoc?.estimatedCost?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty())
    }
    var notes by remember { mutableStateOf(existingDoc?.notes.orEmpty()) }

    val existingAttachments = remember {
        mutableStateListOf<MediaAttachment>().apply { addAll(editing?.attachments.orEmpty()) }
    }
    val removedAttachmentIds = remember { mutableStateListOf<String>() }
    val newPhotoUris = remember { mutableStateListOf<String>() }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) newPhotoUris.add(uri.toString())
    }

    var activeDateTarget by remember { mutableStateOf<String?>(null) }
    if (activeDateTarget != null) {
        val initialDate = if (activeDateTarget == "issue") issueDate ?: today else expiryDate
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { activeDateTarget = null },
            confirmButton = {
                JejakRodaTextButton(
                    text = "Pilih",
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            if (activeDateTarget == "issue") issueDate = picked else expiryDate = picked
                        }
                        activeDateTarget = null
                    }
                )
            },
            dismissButton = {
                JejakRodaTextButton(text = "Batal", onClick = { activeDateTarget = null })
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingDoc == null) "Tambah Dokumen" else "Edit Dokumen",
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
                if (vehicles.size > 1 && lockedVehicleId == null) {
                    val selectedVehicle = vehicles.firstOrNull { it.id == selectedVehicleId }
                    JejakRodaDropdownField(
                        label = "Kendaraan",
                        selectedText = selectedVehicle?.name ?: "Pilih kendaraan",
                        options = vehicles,
                        optionLabel = { it.name },
                        onOptionSelected = { selectedVehicleId = it.id }
                    )
                }

                JejakRodaDropdownField(
                    label = "Jenis Dokumen",
                    selectedText = docType.displayLabel(),
                    options = DocumentType.entries,
                    optionLabel = { it.displayLabel() },
                    onOptionSelected = { newType ->
                        val prevDefault = docType.defaultTitle()
                        docType = newType
                        if (existingDoc == null && (title.isBlank() || title == prevDefault)) {
                            title = newType.defaultTitle()
                        }
                    }
                )

                JejakRodaTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Nama Dokumen"
                )

                JejakRodaTextField(
                    value = docNumber,
                    onValueChange = { docNumber = it },
                    label = "Nomor Dokumen / Polis (Opsional)"
                )

                DateSelectorBox(
                    label = "Tanggal Kedaluwarsa",
                    valueText = Formatters.formatShortDate(expiryDate),
                    onClick = { activeDateTarget = "expiry" }
                )

                DateSelectorBox(
                    label = "Tanggal Terbit (Opsional)",
                    valueText = issueDate?.let(Formatters::formatShortDate) ?: "Belum diisi",
                    onClick = { activeDateTarget = "issue" }
                )

                JejakRodaNumberField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = "Estimasi Biaya Perpanjangan (Opsional)"
                )

                JejakRodaNumberField(
                    value = reminderDaysText,
                    onValueChange = { reminderDaysText = it },
                    label = "Ingatkan Sebelum (Hari)",
                    suffixText = "hari"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Aktifkan Pengingat Jatuh Tempo",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it }
                    )
                }

                JejakRodaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Catatan (Opsional)",
                    singleLine = false,
                    maxLines = 3
                )

                // Lampiran Foto Dokumen
                JejakRodaSecondaryButton(
                    text = "Lampirkan Foto Dokumen",
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (existingAttachments.isNotEmpty() || newPhotoUris.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        existingAttachments.forEach { att ->
                            Box {
                                AsyncImage(
                                    model = File(mediaRoot, att.relativePath),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable {
                                            existingAttachments.remove(att)
                                            removedAttachmentIds.add(att.id)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Hapus foto",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                        newPhotoUris.forEach { uri ->
                            Box {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable { newPhotoUris.remove(uri) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Batal foto",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            JejakRodaPrimaryButton(
                text = "Simpan",
                onClick = {
                    onSave(
                        selectedVehicleId,
                        docType,
                        title,
                        docNumber,
                        issueDate,
                        expiryDate,
                        reminderDaysText.toIntOrNull() ?: 30,
                        reminderEnabled,
                        costText.toDoubleOrNull(),
                        notes,
                        newPhotoUris.toList(),
                        removedAttachmentIds.toList()
                    )
                }
            )
        },
        dismissButton = {
            JejakRodaTextButton(text = "Batal", onClick = onDismiss)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RenewDocumentDialog(
    item: EvaluatedVehicleDocument,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate, Double?, Boolean, String?) -> Unit
) {
    val doc = item.document
    val defaultNextExpiry = remember(doc.expiryDate, today) {
        val base = if (doc.expiryDate.isAfter(today)) doc.expiryDate else today
        if (doc.documentType == DocumentType.STNK) base.plusYears(5) else base.plusYears(1)
    }

    var newIssueDate by remember { mutableStateOf(today) }
    var newExpiryDate by remember { mutableStateOf(defaultNextExpiry) }
    var costText by remember {
        mutableStateOf(doc.estimatedCost?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty())
    }
    var recordExpense by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }
    var pickingTarget by remember { mutableStateOf<String?>(null) }

    if (pickingTarget != null) {
        val initDate = if (pickingTarget == "issue") newIssueDate else newExpiryDate
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingTarget = null },
            confirmButton = {
                JejakRodaTextButton(
                    text = "Pilih",
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            if (pickingTarget == "issue") newIssueDate = picked else newExpiryDate = picked
                        }
                        pickingTarget = null
                    }
                )
            },
            dismissButton = {
                JejakRodaTextButton(text = "Batal", onClick = { pickingTarget = null })
            }
        ) {
            DatePicker(state = state)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Autorenew,
                contentDescription = null,
                tint = JejakRodaTheme.colors.brandAccent
            )
        },
        title = {
            Text(
                text = "Perpanjang ${doc.title}",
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
                Text(
                    text = "Masa berlaku sebelumnya: ${Formatters.formatShortDate(doc.expiryDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
                DateSelectorBox(
                    label = "Tanggal Perpanjangan",
                    valueText = Formatters.formatShortDate(newIssueDate),
                    onClick = { pickingTarget = "issue" }
                )
                DateSelectorBox(
                    label = "Berlaku Sampai (Baru)",
                    valueText = Formatters.formatShortDate(newExpiryDate),
                    onClick = { pickingTarget = "expiry" }
                )
                JejakRodaNumberField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = "Biaya Perpanjangan"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Catat ke Pengeluaran",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Otomatis masuk ke kategori Pajak/Asuransi",
                            style = MaterialTheme.typography.labelSmall,
                            color = JejakRodaTheme.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = recordExpense,
                        onCheckedChange = { recordExpense = it }
                    )
                }
                JejakRodaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Catatan (Opsional)"
                )
            }
        },
        confirmButton = {
            JejakRodaPrimaryButton(
                text = "Simpan Perpanjangan",
                onClick = {
                    onConfirm(
                        newIssueDate,
                        newExpiryDate,
                        costText.toDoubleOrNull(),
                        recordExpense,
                        notes
                    )
                }
            )
        },
        dismissButton = {
            JejakRodaTextButton(text = "Batal", onClick = onDismiss)
        }
    )
}

@Composable
private fun DateSelectorBox(
    label: String,
    valueText: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, JejakRodaTheme.colors.borderStrong)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = label,
                tint = JejakRodaTheme.colors.textSecondary
            )
        }
    }
}

fun DocumentType.displayLabel(): String = when (this) {
    DocumentType.STNK -> "STNK"
    DocumentType.VEHICLE_TAX -> "Pajak Kendaraan"
    DocumentType.INSURANCE -> "Asuransi"
    DocumentType.OTHER -> "Lainnya"
}

private fun DocumentType.defaultTitle(): String = when (this) {
    DocumentType.STNK -> "STNK 5 Tahunan"
    DocumentType.VEHICLE_TAX -> "Pajak Tahunan Kendaraan"
    DocumentType.INSURANCE -> "Asuransi Kendaraan"
    DocumentType.OTHER -> "Dokumen Kendaraan"
}
