package com.ezlab.jejakroda.data.backup

import android.content.Context
import android.net.Uri
import com.ezlab.jejakroda.BuildConfig
import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.BackupErrorReason
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.data.local.dao.BackupDao
import com.ezlab.jejakroda.data.local.database.TransactionRunner
import com.ezlab.jejakroda.data.local.entity.ChecklistItemEntity
import com.ezlab.jejakroda.data.local.entity.ExpenseCategoryEntity
import com.ezlab.jejakroda.data.local.entity.ExpenseEntity
import com.ezlab.jejakroda.data.local.entity.FuelLogEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceComponentEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceLogEntity
import com.ezlab.jejakroda.data.local.entity.MaintenanceScheduleEntity
import com.ezlab.jejakroda.data.local.entity.MediaAttachmentEntity
import com.ezlab.jejakroda.data.local.entity.NotificationSettingEntity
import com.ezlab.jejakroda.data.local.entity.OdometerLogEntity
import com.ezlab.jejakroda.data.local.entity.ServiceRecordEntity
import com.ezlab.jejakroda.data.local.entity.ServiceRecordItemEntity
import com.ezlab.jejakroda.data.local.entity.VehicleChecklistEntity
import com.ezlab.jejakroda.data.local.entity.VehicleDocumentEntity
import com.ezlab.jejakroda.data.local.entity.VehicleEntity
import com.ezlab.jejakroda.domain.model.BackupFormat
import com.ezlab.jejakroda.domain.model.BackupSummary
import com.ezlab.jejakroda.domain.model.ChecklistType
import com.ezlab.jejakroda.domain.model.ComponentCategory
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.DocumentType
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import com.ezlab.jejakroda.domain.model.MaintenanceActionType
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.RestoreMode
import com.ezlab.jejakroda.domain.model.RestoreResult
import com.ezlab.jejakroda.domain.model.ServiceItemType
import com.ezlab.jejakroda.domain.model.ServiceType
import com.ezlab.jejakroda.domain.model.ThemeMode
import com.ezlab.jejakroda.domain.model.VehicleType
import com.ezlab.jejakroda.domain.repository.BackupRepository
import com.ezlab.jejakroda.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupRepositoryImpl(
    private val context: Context,
    private val backupDao: BackupDao,
    private val preferencesRepository: PreferencesRepository,
    private val transactionRunner: TransactionRunner,
    private val validator: BackupValidator,
    private val upcaster: BackupSchemaUpcasterV1ToV2 = BackupSchemaUpcasterV1ToV2(),
    private val dateTimeProvider: DateTimeProvider,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) : BackupRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val mediaRootDir: File
        get() = File(context.filesDir, "media").apply { if (!exists()) mkdirs() }

    override suspend fun getLocalDataSummary(): BackupSummary = withContext(dispatchers.io) {
        BackupSummary(
            schemaVersion = CURRENT_BACKUP_SCHEMA_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAt = dateTimeProvider.nowMillis(),
            format = BackupFormat.ZIP,
            vehicleCount = backupDao.getAllVehicles().size,
            odometerLogCount = backupDao.getAllOdometerLogs().size,
            serviceRecordCount = backupDao.getAllServiceRecords().size,
            scheduleCount = backupDao.getAllMaintenanceSchedules().size,
            maintenanceLogCount = backupDao.getAllMaintenanceLogs().size,
            expenseCount = backupDao.getAllExpenses().size,
            mediaCount = backupDao.getAllMediaAttachments().size,
            documentCount = backupDao.getAllVehicleDocuments().size,
            checklistCount = backupDao.getAllVehicleChecklists().size,
            fuelLogCount = backupDao.getAllFuelLogs().size
        )
    }

    override suspend fun exportBackup(
        destinationUriString: String,
        format: BackupFormat
    ): AppResult<BackupSummary> = withContext(dispatchers.io) {
        try {
            val payload = buildBackupPayload()
            val backupJsonBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
            val destUri = Uri.parse(destinationUriString)

            context.contentResolver.openOutputStream(destUri)?.use { outStream ->
                when (format) {
                    BackupFormat.JSON -> {
                        outStream.write(backupJsonBytes)
                        outStream.flush()
                    }
                    BackupFormat.ZIP -> {
                        val sha = validator.computeSha256(backupJsonBytes)
                        val manifest = BackupManifestDto(
                            backupFormatVersion = 1,
                            schemaVersion = payload.schemaVersion,
                            appVersion = payload.appVersion,
                            backupJsonSha256 = sha,
                            mediaCount = payload.data.mediaAttachments.size,
                            createdAt = payload.exportedAt
                        )
                        val manifestBytes = json.encodeToString(manifest).toByteArray(Charsets.UTF_8)

                        ZipOutputStream(outStream).use { zos ->
                            zos.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                            zos.write(manifestBytes)
                            zos.closeEntry()

                            zos.putNextEntry(ZipEntry(BACKUP_JSON_ENTRY))
                            zos.write(backupJsonBytes)
                            zos.closeEntry()

                            val buffer = ByteArray(STREAM_BUFFER_SIZE)
                            payload.data.mediaAttachments.forEach { att ->
                                if (validator.isSafeRelativePath(att.relativePath)) {
                                    val file = File(mediaRootDir, att.relativePath)
                                    if (file.exists() && file.isFile) {
                                        zos.putNextEntry(ZipEntry("$MEDIA_PREFIX${att.relativePath}"))
                                        FileInputStream(file).use { fis ->
                                            var read: Int
                                            while (fis.read(buffer).also { read = it } != -1) {
                                                zos.write(buffer, 0, read)
                                            }
                                        }
                                        zos.closeEntry()
                                    }
                                }
                            }
                        }
                    }
                }
            } ?: return@withContext AppResult.Error(AppError.Storage("Tidak dapat menulis ke lokasi file tujuan."))

            AppResult.Success(payload.toSummary(format))
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal mengekspor backup", t)
            AppResult.Error(AppError.Storage("Gagal mengekspor backup. Pastikan penyimpanan tersedia."))
        }
    }

    override suspend fun inspectBackup(sourceUriString: String): AppResult<BackupSummary> =
        withContext(dispatchers.io) {
            when (val parsed = readAndValidateBackup(sourceUriString)) {
                is AppResult.Success -> AppResult.Success(parsed.data.payload.toSummary(parsed.data.format))
                is AppResult.Error -> parsed
            }
        }

    override suspend fun restoreBackup(
        sourceUriString: String,
        mode: RestoreMode
    ): AppResult<RestoreResult> = withContext(dispatchers.io) {
        val parsed = when (val res = readAndValidateBackup(sourceUriString)) {
            is AppResult.Success -> res.data
            is AppResult.Error -> return@withContext res
        }

        // Buat safety snapshot folder media sebelum modifikasi
        val safetyBackupDir = File(context.cacheDir, "media_rollback_${System.currentTimeMillis()}")
        try {
            if (mediaRootDir.exists()) {
                mediaRootDir.copyRecursively(safetyBackupDir, overwrite = true)
            }

            // 1. Transaksi Room Atomik (jika gagal -> otomatis rollback DB!)
            val data = parsed.payload.data
            transactionRunner.runInTransaction {
                if (mode == RestoreMode.REPLACE_ALL) {
                    clearAllTablesLocked()
                    insertAllTablesLocked(data)
                } else {
                    mergeAllTablesLocked(data)
                }
            }

            // 2. Pulihkan preferensi DataStore
            restorePreferences(parsed.payload.appPreferences)

            // 3. Ekstrak file media jika format ZIP
            var mediaRestored = 0
            if (parsed.format == BackupFormat.ZIP) {
                if (mode == RestoreMode.REPLACE_ALL) {
                    mediaRootDir.deleteRecursively()
                    mediaRootDir.mkdirs()
                }
                mediaRestored = extractMediaFromZip(sourceUriString)
            }

            safetyBackupDir.deleteRecursively()
            AppResult.Success(
                RestoreResult(
                    mode = mode,
                    vehiclesRestored = data.vehicles.size,
                    servicesRestored = data.serviceRecords.size,
                    schedulesRestored = data.maintenanceSchedules.size,
                    mediaRestored = mediaRestored
                )
            )
        } catch (t: Throwable) {
            logger.e(TAG, "Restore gagal, memulihkan media dari safety snapshot", t)
            // Rollback media folder jika sudah sempat berubah
            runCatching {
                if (safetyBackupDir.exists()) {
                    mediaRootDir.deleteRecursively()
                    safetyBackupDir.copyRecursively(mediaRootDir, overwrite = true)
                    safetyBackupDir.deleteRecursively()
                }
            }
            AppResult.Error(
                AppError.BackupInvalid(
                    reason = BackupErrorReason.CORRUPT_FILE,
                    detail = "Proses pemulihan gagal dan dibatalkan. Data lama Anda tetap aman."
                )
            )
        }
    }

    private data class ParsedBackup(
        val format: BackupFormat,
        val payload: BackupPayloadDto
    )

    private fun readAndValidateBackup(sourceUriString: String): AppResult<ParsedBackup> {
        return try {
            val uri = Uri.parse(sourceUriString)
            val isZip = isZipStream(uri)
            if (isZip) {
                var manifestBytes: ByteArray? = null
                var backupJsonBytes: ByteArray? = null
                var totalReadBytes = 0L

                context.contentResolver.openInputStream(uri)?.use { raw ->
                    ZipInputStream(BufferedInputStream(raw)).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (!validator.isSafeZipEntryName(entry.name)) {
                                return AppResult.Error(
                                    AppError.BackupInvalid(
                                        BackupErrorReason.UNSAFE_ZIP_PATH,
                                        "File ZIP mengandung path tidak aman."
                                    )
                                )
                            }
                            if (entry.name == MANIFEST_ENTRY) {
                                manifestBytes = readBoundedBytes(zis, BackupValidator.MAX_EXTRACTED_BYTES - totalReadBytes)
                                totalReadBytes += manifestBytes!!.size
                            } else if (entry.name == BACKUP_JSON_ENTRY) {
                                backupJsonBytes = readBoundedBytes(zis, BackupValidator.MAX_EXTRACTED_BYTES - totalReadBytes)
                                totalReadBytes += backupJsonBytes!!.size
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                } ?: return AppResult.Error(AppError.BackupInvalid(BackupErrorReason.CORRUPT_FILE, "Tidak dapat membuka file backup."))

                val jsonBytes = backupJsonBytes
                    ?: return AppResult.Error(AppError.BackupInvalid(BackupErrorReason.CORRUPT_FILE, "File backup.json tidak ditemukan di dalam ZIP."))

                manifestBytes?.let { mBytes ->
                    val manifest = json.decodeFromString<BackupManifestDto>(mBytes.toString(Charsets.UTF_8))
                    if (!validator.verifySha256(jsonBytes, manifest.backupJsonSha256)) {
                        return AppResult.Error(
                            AppError.BackupInvalid(
                                BackupErrorReason.CHECKSUM_MISMATCH,
                                "Checksum SHA-256 tidak cocok. File backup mungkin rusak atau telah diubah."
                            )
                        )
                    }
                }

                val rawPayload = json.decodeFromString<BackupPayloadDto>(jsonBytes.toString(Charsets.UTF_8))
                validator.validatePayload(rawPayload)?.let { return AppResult.Error(it) }
                val payload = upcaster.upcastIfNeeded(rawPayload)
                AppResult.Success(ParsedBackup(BackupFormat.ZIP, payload))
            } else {
                val jsonBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return AppResult.Error(AppError.BackupInvalid(BackupErrorReason.CORRUPT_FILE, "Tidak dapat membaca file JSON."))
                val rawPayload = json.decodeFromString<BackupPayloadDto>(jsonBytes.toString(Charsets.UTF_8))
                validator.validatePayload(rawPayload)?.let { return AppResult.Error(it) }
                val payload = upcaster.upcastIfNeeded(rawPayload)
                AppResult.Success(ParsedBackup(BackupFormat.JSON, payload))
            }
        } catch (t: Throwable) {
            logger.e(TAG, "Validasi file backup gagal", t)
            AppResult.Error(
                AppError.BackupInvalid(
                    BackupErrorReason.CORRUPT_FILE,
                    "File tidak dikenali sebagai backup Jejak Roda yang valid."
                )
            )
        }
    }

    private fun isZipStream(uri: Uri): Boolean {
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            val header = ByteArray(4)
            val count = stream.read(header)
            count >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
        } ?: false
    }

    private fun readBoundedBytes(zis: ZipInputStream, maxBytes: Long): ByteArray {
        val baos = ByteArrayOutputStream()
        val buffer = ByteArray(STREAM_BUFFER_SIZE)
        var total = 0L
        var read: Int
        while (zis.read(buffer).also { read = it } != -1) {
            total += read
            if (total > maxBytes) throw SecurityException("Ukuran ekstraksi melebihi batas aman.")
            baos.write(buffer, 0, read)
        }
        return baos.toByteArray()
    }

    private fun extractMediaFromZip(sourceUriString: String): Int {
        var count = 0
        var totalExtracted = 0L
        val canonicalRoot = mediaRootDir.canonicalPath
        val buffer = ByteArray(STREAM_BUFFER_SIZE)

        context.contentResolver.openInputStream(Uri.parse(sourceUriString))?.use { raw ->
            ZipInputStream(BufferedInputStream(raw)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.startsWith(MEDIA_PREFIX)) {
                        val rel = entry.name.removePrefix(MEDIA_PREFIX)
                        if (validator.isSafeRelativePath(rel)) {
                            val outFile = File(mediaRootDir, rel)
                            if (outFile.canonicalPath.startsWith(canonicalRoot)) {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    var read: Int
                                    while (zis.read(buffer).also { read = it } != -1) {
                                        totalExtracted += read
                                        if (totalExtracted > BackupValidator.MAX_EXTRACTED_BYTES) {
                                            throw SecurityException("Ukuran media melebihi batas aman.")
                                        }
                                        fos.write(buffer, 0, read)
                                    }
                                }
                                count++
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return count
    }

    private suspend fun buildBackupPayload(): BackupPayloadDto {
        val prefs = preferencesRepository.observePreferences().first()
        return BackupPayloadDto(
            schemaVersion = CURRENT_BACKUP_SCHEMA_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAt = dateTimeProvider.nowMillis(),
            deviceTimezone = dateTimeProvider.zoneId().id,
            appPreferences = AppPreferencesBackupDto(
                themeMode = prefs.themeMode.name,
                distanceUnit = prefs.distanceUnit.name,
                currencyCode = prefs.currencyCode.name,
                defaultWarningPercent = prefs.defaultWarningPercent,
                defaultReminderBeforeKm = prefs.defaultReminderBeforeKm,
                defaultReminderBeforeDays = prefs.defaultReminderBeforeDays,
                defaultDueGraceKm = prefs.defaultDueGraceKm,
                defaultDueGraceDays = prefs.defaultDueGraceDays
            ),
            data = BackupDataDto(
                expenseCategories = backupDao.getAllExpenseCategories().map { it.toDto() },
                maintenanceComponents = backupDao.getAllMaintenanceComponents().map { it.toDto() },
                vehicles = backupDao.getAllVehicles().map { it.toDto() },
                odometerLogs = backupDao.getAllOdometerLogs().map { it.toDto() },
                serviceRecords = backupDao.getAllServiceRecords().map { it.toDto() },
                serviceRecordItems = backupDao.getAllServiceRecordItems().map { it.toDto() },
                maintenanceSchedules = backupDao.getAllMaintenanceSchedules().map { it.toDto() },
                maintenanceLogs = backupDao.getAllMaintenanceLogs().map { it.toDto() },
                expenses = backupDao.getAllExpenses().map { it.toDto() },
                vehicleDocuments = backupDao.getAllVehicleDocuments().map { it.toDto() },
                vehicleChecklists = backupDao.getAllVehicleChecklists().map { it.toDto() },
                checklistItems = backupDao.getAllChecklistItems().map { it.toDto() },
                fuelLogs = backupDao.getAllFuelLogs().map { it.toDto() },
                notificationSettings = backupDao.getAllNotificationSettings().map { it.toDto() },
                mediaAttachments = backupDao.getAllMediaAttachments().map { it.toDto() }
            )
        )
    }

    private suspend fun clearAllTablesLocked() {
        backupDao.clearNotificationDispatchLogs()
        backupDao.clearMediaAttachments()
        backupDao.clearNotificationSettings()
        backupDao.clearExpenses()
        backupDao.clearChecklistItems()
        backupDao.clearVehicleChecklists()
        backupDao.clearFuelLogs()
        backupDao.clearVehicleDocuments()
        backupDao.clearMaintenanceLogs()
        backupDao.clearServiceRecordItems()
        backupDao.clearMaintenanceSchedules()
        backupDao.clearServiceRecords()
        backupDao.clearOdometerLogs()
        backupDao.clearVehicles()
        backupDao.clearMaintenanceComponents()
        backupDao.clearExpenseCategories()
    }

    private suspend fun insertAllTablesLocked(data: BackupDataDto) {
        if (data.expenseCategories.isNotEmpty()) backupDao.upsertExpenseCategories(data.expenseCategories.map { it.toEntity() })
        if (data.maintenanceComponents.isNotEmpty()) backupDao.upsertMaintenanceComponents(data.maintenanceComponents.map { it.toEntity() })
        if (data.vehicles.isNotEmpty()) backupDao.upsertVehicles(enforceSinglePrimary(data.vehicles.map { it.toEntity() }))
        if (data.odometerLogs.isNotEmpty()) backupDao.upsertOdometerLogs(data.odometerLogs.map { it.toEntity() })
        if (data.serviceRecords.isNotEmpty()) backupDao.upsertServiceRecords(data.serviceRecords.map { it.toEntity() })
        if (data.maintenanceSchedules.isNotEmpty()) backupDao.upsertMaintenanceSchedules(data.maintenanceSchedules.map { it.toEntity() })
        if (data.vehicleDocuments.isNotEmpty()) backupDao.upsertVehicleDocuments(data.vehicleDocuments.map { it.toEntity() })
        if (data.vehicleChecklists.isNotEmpty()) backupDao.upsertVehicleChecklists(data.vehicleChecklists.map { it.toEntity() })
        if (data.checklistItems.isNotEmpty()) backupDao.upsertChecklistItems(data.checklistItems.map { it.toEntity() })
        if (data.fuelLogs.isNotEmpty()) backupDao.upsertFuelLogs(data.fuelLogs.map { it.toEntity() })
        if (data.serviceRecordItems.isNotEmpty()) backupDao.upsertServiceRecordItems(data.serviceRecordItems.map { it.toEntity() })
        if (data.maintenanceLogs.isNotEmpty()) backupDao.upsertMaintenanceLogs(data.maintenanceLogs.map { it.toEntity() })
        if (data.expenses.isNotEmpty()) backupDao.upsertExpenses(data.expenses.map { it.toEntity() })
        if (data.notificationSettings.isNotEmpty()) backupDao.upsertNotificationSettings(data.notificationSettings.map { it.toEntity() })
        if (data.mediaAttachments.isNotEmpty()) backupDao.upsertMediaAttachments(data.mediaAttachments.map { it.toEntity() })
    }

    private suspend fun mergeAllTablesLocked(data: BackupDataDto) {
        val existingCats = backupDao.getAllExpenseCategories().associateBy { it.id }
        backupDao.upsertExpenseCategories(
            data.expenseCategories.filter { it.id !in existingCats }.map { it.toEntity() }
        )

        val existingComps = backupDao.getAllMaintenanceComponents().associateBy { it.id }
        backupDao.upsertMaintenanceComponents(
            data.maintenanceComponents.filter {
                val ex = existingComps[it.id]
                ex == null || it.updatedAt > ex.updatedAt
            }.map { it.toEntity() }
        )

        val existingVehicles = backupDao.getAllVehicles().associateBy { it.id }
        val mergedVehicles = (existingVehicles.values.toList() + data.vehicles.map { it.toEntity() })
            .groupBy { it.id }
            .values
            .map { group -> group.maxBy { it.updatedAt } }
        backupDao.upsertVehicles(enforceSinglePrimary(mergedVehicles))

        val existingOdo = backupDao.getAllOdometerLogs().associateBy { it.id }
        backupDao.upsertOdometerLogs(
            data.odometerLogs.filter {
                val ex = existingOdo[it.id]
                ex == null || it.updatedAt > ex.updatedAt
            }.map { it.toEntity() }
        )

        val existingSrv = backupDao.getAllServiceRecords().associateBy { it.id }
        backupDao.upsertServiceRecords(
            data.serviceRecords.filter {
                val ex = existingSrv[it.id]
                ex == null || it.updatedAt > ex.updatedAt
            }.map { it.toEntity() }
        )

        val existingSched = backupDao.getAllMaintenanceSchedules().associateBy { it.id }
        backupDao.upsertMaintenanceSchedules(
            data.maintenanceSchedules.filter {
                val ex = existingSched[it.id]
                ex == null || it.updatedAt > ex.updatedAt
            }.map { it.toEntity() }
        )

        val existingItems = backupDao.getAllServiceRecordItems().associateBy { it.id }
        backupDao.upsertServiceRecordItems(
            data.serviceRecordItems.filter { it.id !in existingItems }.map { it.toEntity() }
        )

        val existingMLogs = backupDao.getAllMaintenanceLogs().associateBy { it.id }
        backupDao.upsertMaintenanceLogs(
            data.maintenanceLogs.filter {
                val ex = existingMLogs[it.id]
                ex == null || it.updatedAt > ex.updatedAt
            }.map { it.toEntity() }
        )

        val existingDocs = backupDao.getAllVehicleDocuments().associateBy { it.id }
        backupDao.upsertVehicleDocuments(
            data.vehicleDocuments.filter {
                val ex = existingDocs[it.id]
                ex == null || it.updatedAt > ex.updatedAt
            }.map { it.toEntity() }
        )

        val existingChecklists = backupDao.getAllVehicleChecklists().associateBy { it.id }
        backupDao.upsertVehicleChecklists(
            data.vehicleChecklists.filter {
                val ex = existingChecklists[it.id]
                ex == null || it.updatedAt > ex.updatedAt
            }.map { it.toEntity() }
        )

        val existingChecklistItems = backupDao.getAllChecklistItems().associateBy { it.id }
        backupDao.upsertChecklistItems(
            data.checklistItems.filter { it.id !in existingChecklistItems }.map { it.toEntity() }
        )

        val existingFuel = backupDao.getAllFuelLogs().associateBy { it.id }
        backupDao.upsertFuelLogs(
            data.fuelLogs.filter {
                val ex = existingFuel[it.id]
                ex == null || it.updatedAt > ex.updatedAt
            }.map { it.toEntity() }
        )

        val existingExp = backupDao.getAllExpenses().associateBy { it.id }
        backupDao.upsertExpenses(
            data.expenses.filter {
                val ex = existingExp[it.id]
                ex == null || it.updatedAt > ex.updatedAt
            }.map { it.toEntity() }
        )

        val existingNotif = backupDao.getAllNotificationSettings().associateBy { it.id }
        backupDao.upsertNotificationSettings(
            data.notificationSettings.filter {
                val ex = existingNotif[it.id]
                ex == null || it.updatedAt > ex.updatedAt
            }.map { it.toEntity() }
        )

        val existingMedia = backupDao.getAllMediaAttachments().associateBy { it.id }
        backupDao.upsertMediaAttachments(
            data.mediaAttachments.filter { it.id !in existingMedia }.map { it.toEntity() }
        )
    }

    private fun enforceSinglePrimary(vehicles: List<VehicleEntity>): List<VehicleEntity> {
        val primaries = vehicles.filter { it.isPrimary }
        if (primaries.size <= 1) return vehicles
        val winnerId = primaries.maxBy { it.updatedAt }.id
        return vehicles.map { v -> if (v.isPrimary && v.id != winnerId) v.copy(isPrimary = false) else v }
    }

    private suspend fun restorePreferences(dto: AppPreferencesBackupDto) {
        runCatching { ThemeMode.valueOf(dto.themeMode) }.getOrNull()?.let { preferencesRepository.setThemeMode(it) }
        runCatching { DistanceUnit.valueOf(dto.distanceUnit) }.getOrNull()?.let { preferencesRepository.setDistanceUnit(it) }
        runCatching { CurrencyCode.valueOf(dto.currencyCode) }.getOrNull()?.let { preferencesRepository.setCurrencyCode(it) }
        preferencesRepository.updateDefaultThresholds(
            warningPercent = dto.defaultWarningPercent,
            reminderBeforeKm = dto.defaultReminderBeforeKm,
            reminderBeforeDays = dto.defaultReminderBeforeDays,
            dueGraceKm = dto.defaultDueGraceKm,
            dueGraceDays = dto.defaultDueGraceDays
        )
        preferencesRepository.setOnboardingCompleted(true)
    }

    private fun BackupPayloadDto.toSummary(format: BackupFormat) = BackupSummary(
        schemaVersion = schemaVersion,
        appVersion = appVersion,
        exportedAt = exportedAt,
        format = format,
        vehicleCount = data.vehicles.size,
        odometerLogCount = data.odometerLogs.size,
        serviceRecordCount = data.serviceRecords.size,
        scheduleCount = data.maintenanceSchedules.size,
        maintenanceLogCount = data.maintenanceLogs.size,
        expenseCount = data.expenses.size,
        mediaCount = data.mediaAttachments.size,
        documentCount = data.vehicleDocuments.size,
        checklistCount = data.vehicleChecklists.size,
        fuelLogCount = data.fuelLogs.size
    )

    // === Entity <-> DTO Mappers ===
    private fun ExpenseCategoryEntity.toDto() = ExpenseCategoryDto(id, code, name, iconName, colorHex, isSystemDefault, isArchived, sortOrder)
    private fun ExpenseCategoryDto.toEntity() = ExpenseCategoryEntity(id, code, name, iconName, colorHex, isSystemDefault, isArchived, sortOrder)

    private fun MaintenanceComponentEntity.toDto() = MaintenanceComponentDto(id, name, category.name, applicableVehicleType?.name, defaultTrackingMode.name, defaultIntervalKm, defaultIntervalMonths, defaultIntervalDays, description, isSystemTemplate, isActive, createdAt, updatedAt)
    private fun MaintenanceComponentDto.toEntity() = MaintenanceComponentEntity(id, name, ComponentCategory.valueOf(category), applicableVehicleType?.let(VehicleType::valueOf), MaintenanceTrackingMode.valueOf(defaultTrackingMode), defaultIntervalKm, defaultIntervalMonths, defaultIntervalDays, description, isSystemTemplate, isActive, createdAt, updatedAt)

    private fun VehicleEntity.toDto() = VehicleDto(id, name, vehicleType.name, brand, model, manufactureYear, licensePlate, vinNumber, engineNumber, photoAttachmentId, purchaseDate?.toString(), initialOdometerKm, currentOdometerKm, currentCumulativeKm, isPrimary, isArchived, notes, createdAt, updatedAt)
    private fun VehicleDto.toEntity() = VehicleEntity(id, name, VehicleType.valueOf(vehicleType), brand, model, manufactureYear, licensePlate, vinNumber, engineNumber, photoAttachmentId, purchaseDate?.let(LocalDate::parse), initialOdometerKm, currentOdometerKm, currentCumulativeKm, isPrimary, isArchived, notes, createdAt, updatedAt)

    private fun OdometerLogEntity.toDto() = OdometerLogDto(id, vehicleId, odometerKm, cumulativeDistanceKm, deltaKm, entryType.name, previousPanelKm, recordedDate.toString(), recordedAt, notes, photoAttachmentId, sourceReferenceId, createdAt, updatedAt)
    private fun OdometerLogDto.toEntity() = OdometerLogEntity(id, vehicleId, odometerKm, cumulativeDistanceKm, deltaKm, OdometerEntryType.valueOf(entryType), previousPanelKm, LocalDate.parse(recordedDate), recordedAt, notes, photoAttachmentId, sourceReferenceId, createdAt, updatedAt)

    private fun ServiceRecordEntity.toDto() = ServiceRecordDto(id, vehicleId, serviceDate.toString(), odometerKm, cumulativeDistanceKm, serviceType.name, workshopName, partsCost, laborCost, totalCost, notes, createdAt, updatedAt)
    private fun ServiceRecordDto.toEntity() = ServiceRecordEntity(id, vehicleId, LocalDate.parse(serviceDate), odometerKm, cumulativeDistanceKm, ServiceType.valueOf(serviceType), workshopName, partsCost, laborCost, totalCost, notes, createdAt, updatedAt)

    private fun ServiceRecordItemEntity.toDto() = ServiceRecordItemDto(id, serviceRecordId, itemType.name, componentId, scheduleId, itemNameSnapshot, quantity, unitCost, subtotalCost, didResetSchedule, notes)
    private fun ServiceRecordItemDto.toEntity() = ServiceRecordItemEntity(id, serviceRecordId, ServiceItemType.valueOf(itemType), componentId, scheduleId, itemNameSnapshot, quantity, unitCost, subtotalCost, didResetSchedule, notes)

    private fun MaintenanceScheduleEntity.toDto() = MaintenanceScheduleDto(id, vehicleId, componentId, customName, trackingMode.name, intervalKm, intervalMonths, intervalDays, lastDoneOdometerKm, lastDoneCumulativeKm, lastDoneDate?.toString(), lastConditionStatus?.name, warningThresholdPercent, reminderBeforeKm, reminderBeforeDays, isReminderEnabled, isActive, notes, createdAt, updatedAt)
    private fun MaintenanceScheduleDto.toEntity() = MaintenanceScheduleEntity(id, vehicleId, componentId, customName, MaintenanceTrackingMode.valueOf(trackingMode), intervalKm, intervalMonths, intervalDays, lastDoneOdometerKm, lastDoneCumulativeKm, lastDoneDate?.let(LocalDate::parse), lastConditionStatus?.let(ConditionStatus::valueOf), warningThresholdPercent, reminderBeforeKm, reminderBeforeDays, isReminderEnabled, isActive, notes, createdAt, updatedAt)

    private fun MaintenanceLogEntity.toDto() = MaintenanceLogDto(id, vehicleId, scheduleId, componentId, serviceRecordId, componentNameSnapshot, actionType.name, performedDate.toString(), odometerKm, cumulativeDistanceKm, cost, conditionResult?.name, notes, createdAt, updatedAt)
    private fun MaintenanceLogDto.toEntity() = MaintenanceLogEntity(id, vehicleId, scheduleId, componentId, serviceRecordId, componentNameSnapshot, MaintenanceActionType.valueOf(actionType), LocalDate.parse(performedDate), odometerKm, cumulativeDistanceKm, cost, conditionResult?.let(ConditionStatus::valueOf), notes, createdAt, updatedAt)

    private fun ExpenseEntity.toDto() = ExpenseDto(
        id = id,
        vehicleId = vehicleId,
        categoryId = categoryId,
        sourceType = sourceType.name,
        serviceRecordId = serviceRecordId,
        documentId = documentId,
        fuelLogId = fuelLogId,
        title = title,
        amount = amount,
        expenseDate = expenseDate.toString(),
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun ExpenseDto.toEntity() = ExpenseEntity(
        id = id,
        vehicleId = vehicleId,
        categoryId = categoryId,
        sourceType = ExpenseSourceType.valueOf(sourceType),
        serviceRecordId = serviceRecordId,
        documentId = documentId,
        fuelLogId = fuelLogId,
        title = title,
        amount = amount,
        expenseDate = LocalDate.parse(expenseDate),
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun VehicleDocumentEntity.toDto() = VehicleDocumentDto(
        id, vehicleId, documentType.name, title, documentNumber, issueDate?.toString(), expiryDate.toString(),
        reminderDaysBefore, isReminderEnabled, estimatedCost, notes, createdAt, updatedAt
    )
    private fun VehicleDocumentDto.toEntity() = VehicleDocumentEntity(
        id, vehicleId, DocumentType.valueOf(documentType), title, documentNumber,
        issueDate?.let(LocalDate::parse), LocalDate.parse(expiryDate),
        reminderDaysBefore, isReminderEnabled, estimatedCost, notes, createdAt, updatedAt
    )

    private fun VehicleChecklistEntity.toDto() = VehicleChecklistDto(
        id, vehicleId, checklistType.name, title, checkedDate.toString(), odometerKm,
        goodCount, needsCheckCount, needsRepairCount, notes, createdAt, updatedAt
    )
    private fun VehicleChecklistDto.toEntity() = VehicleChecklistEntity(
        id, vehicleId, ChecklistType.valueOf(checklistType), title, LocalDate.parse(checkedDate), odometerKm,
        goodCount, needsCheckCount, needsRepairCount, notes, createdAt, updatedAt
    )

    private fun ChecklistItemEntity.toDto() = ChecklistItemDto(
        id, checklistId, itemName, conditionStatus.name, sortOrder, notes
    )
    private fun ChecklistItemDto.toEntity() = ChecklistItemEntity(
        id, checklistId, itemName, ConditionStatus.valueOf(conditionStatus), sortOrder, notes
    )

    private fun FuelLogEntity.toDto() = FuelLogDto(
        id, vehicleId, refuelDate.toString(), recordedAt, odometerKm, cumulativeDistanceKm,
        volumeLiters, pricePerLiter, totalCost, fuelType, isFullTank, isMissedPrevious,
        calculatedKmPerLiter, calculatedCostPerKm, notes, createdAt, updatedAt
    )
    private fun FuelLogDto.toEntity() = FuelLogEntity(
        id, vehicleId, LocalDate.parse(refuelDate), recordedAt, odometerKm, cumulativeDistanceKm,
        volumeLiters, pricePerLiter, totalCost, fuelType, isFullTank, isMissedPrevious,
        calculatedKmPerLiter, calculatedCostPerKm, notes, createdAt, updatedAt
    )

    private fun NotificationSettingEntity.toDto() = NotificationSettingDto(id, vehicleId, enableApproaching, enableDueOverdue, enableDocumentExpiry, enableOdometerReminder, odometerReminderIntervalDays, enableInspectionReminder, inspectionReminderIntervalDays, preferredHour, preferredMinute, overdueRepeatDays, updatedAt)
    private fun NotificationSettingDto.toEntity() = NotificationSettingEntity(id, vehicleId, enableApproaching, enableDueOverdue, enableDocumentExpiry, enableOdometerReminder, odometerReminderIntervalDays, enableInspectionReminder, inspectionReminderIntervalDays, preferredHour, preferredMinute, overdueRepeatDays, updatedAt)

    private fun MediaAttachmentEntity.toDto() = MediaAttachmentDto(id, vehicleId, ownerType.name, ownerId, relativePath, mimeType, fileSizeBytes, sha256Hash, createdAt)
    private fun MediaAttachmentDto.toEntity() = MediaAttachmentEntity(id, vehicleId, MediaOwnerType.valueOf(ownerType), ownerId, relativePath, mimeType, fileSizeBytes, sha256Hash, createdAt)

    companion object {
        private const val TAG = "BackupRepositoryImpl"
        private const val MANIFEST_ENTRY = "manifest.json"
        private const val BACKUP_JSON_ENTRY = "backup.json"
        private const val MEDIA_PREFIX = "media/"
        private const val STREAM_BUFFER_SIZE = 8 * 1024
    }
}
