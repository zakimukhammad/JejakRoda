package com.ezlab.jejakroda.data.backup

import kotlinx.serialization.Serializable

@Serializable
data class BackupManifestDto(
    val backupFormatVersion: Int = 1,
    val schemaVersion: Int = CURRENT_BACKUP_SCHEMA_VERSION,
    val appVersion: String,
    val backupJsonSha256: String,
    val mediaCount: Int,
    val createdAt: Long
)

@Serializable
data class BackupPayloadDto(
    val schemaVersion: Int = CURRENT_BACKUP_SCHEMA_VERSION,
    val appVersion: String,
    val exportedAt: Long,
    val deviceTimezone: String,
    val appPreferences: AppPreferencesBackupDto = AppPreferencesBackupDto(),
    val data: BackupDataDto = BackupDataDto()
)

@Serializable
data class AppPreferencesBackupDto(
    val themeMode: String = "SYSTEM",
    val distanceUnit: String = "KM",
    val currencyCode: String = "IDR",
    val defaultWarningPercent: Double = 0.85,
    val defaultReminderBeforeKm: Double = 500.0,
    val defaultReminderBeforeDays: Int = 14,
    val defaultDueGraceKm: Double = 100.0,
    val defaultDueGraceDays: Int = 0
)

@Serializable
data class BackupDataDto(
    val expenseCategories: List<ExpenseCategoryDto> = emptyList(),
    val maintenanceComponents: List<MaintenanceComponentDto> = emptyList(),
    val vehicles: List<VehicleDto> = emptyList(),
    val odometerLogs: List<OdometerLogDto> = emptyList(),
    val serviceRecords: List<ServiceRecordDto> = emptyList(),
    val serviceRecordItems: List<ServiceRecordItemDto> = emptyList(),
    val maintenanceSchedules: List<MaintenanceScheduleDto> = emptyList(),
    val maintenanceLogs: List<MaintenanceLogDto> = emptyList(),
    val expenses: List<ExpenseDto> = emptyList(),
    val vehicleDocuments: List<VehicleDocumentDto> = emptyList(),
    val vehicleChecklists: List<VehicleChecklistDto> = emptyList(),
    val checklistItems: List<ChecklistItemDto> = emptyList(),
    val fuelLogs: List<FuelLogDto> = emptyList(),
    val notificationSettings: List<NotificationSettingDto> = emptyList(),
    val mediaAttachments: List<MediaAttachmentDto> = emptyList()
)

@Serializable
data class ExpenseCategoryDto(
    val id: String,
    val code: String? = null,
    val name: String,
    val iconName: String,
    val colorHex: String,
    val isSystemDefault: Boolean = false,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0
)

@Serializable
data class MaintenanceComponentDto(
    val id: String,
    val name: String,
    val category: String,
    val applicableVehicleType: String? = null,
    val defaultTrackingMode: String,
    val defaultIntervalKm: Double? = null,
    val defaultIntervalMonths: Int? = null,
    val defaultIntervalDays: Int? = null,
    val description: String? = null,
    val isSystemTemplate: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class VehicleDto(
    val id: String,
    val name: String,
    val vehicleType: String,
    val brand: String,
    val model: String,
    val manufactureYear: Int,
    val licensePlate: String? = null,
    val vinNumber: String? = null,
    val engineNumber: String? = null,
    val photoAttachmentId: String? = null,
    val purchaseDate: String? = null,
    val initialOdometerKm: Double,
    val currentOdometerKm: Double,
    val currentCumulativeKm: Double,
    val isPrimary: Boolean = false,
    val isArchived: Boolean = false,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class OdometerLogDto(
    val id: String,
    val vehicleId: String,
    val odometerKm: Double,
    val cumulativeDistanceKm: Double,
    val deltaKm: Double = 0.0,
    val entryType: String,
    val previousPanelKm: Double? = null,
    val recordedDate: String,
    val recordedAt: Long,
    val notes: String? = null,
    val photoAttachmentId: String? = null,
    val sourceReferenceId: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class ServiceRecordDto(
    val id: String,
    val vehicleId: String,
    val serviceDate: String,
    val odometerKm: Double,
    val cumulativeDistanceKm: Double,
    val serviceType: String,
    val workshopName: String? = null,
    val partsCost: Double = 0.0,
    val laborCost: Double = 0.0,
    val totalCost: Double = 0.0,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class ServiceRecordItemDto(
    val id: String,
    val serviceRecordId: String,
    val itemType: String,
    val componentId: String? = null,
    val scheduleId: String? = null,
    val itemNameSnapshot: String,
    val quantity: Double = 1.0,
    val unitCost: Double = 0.0,
    val subtotalCost: Double = 0.0,
    val didResetSchedule: Boolean = false,
    val notes: String? = null
)

@Serializable
data class MaintenanceScheduleDto(
    val id: String,
    val vehicleId: String,
    val componentId: String? = null,
    val customName: String,
    val trackingMode: String,
    val intervalKm: Double? = null,
    val intervalMonths: Int? = null,
    val intervalDays: Int? = null,
    val lastDoneOdometerKm: Double? = null,
    val lastDoneCumulativeKm: Double? = null,
    val lastDoneDate: String? = null,
    val lastConditionStatus: String? = null,
    val warningThresholdPercent: Double? = null,
    val reminderBeforeKm: Double? = null,
    val reminderBeforeDays: Int? = null,
    val isReminderEnabled: Boolean = true,
    val isActive: Boolean = true,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class MaintenanceLogDto(
    val id: String,
    val vehicleId: String,
    val scheduleId: String? = null,
    val componentId: String? = null,
    val serviceRecordId: String? = null,
    val componentNameSnapshot: String,
    val actionType: String,
    val performedDate: String,
    val odometerKm: Double,
    val cumulativeDistanceKm: Double,
    val cost: Double = 0.0,
    val conditionResult: String? = null,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class ExpenseDto(
    val id: String,
    val vehicleId: String,
    val categoryId: String,
    val sourceType: String,
    val serviceRecordId: String? = null,
    val documentId: String? = null,
    val fuelLogId: String? = null,
    val title: String,
    val amount: Double,
    val expenseDate: String,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class VehicleDocumentDto(
    val id: String,
    val vehicleId: String,
    val documentType: String,
    val title: String,
    val documentNumber: String? = null,
    val issueDate: String? = null,
    val expiryDate: String,
    val reminderDaysBefore: Int = 30,
    val isReminderEnabled: Boolean = true,
    val estimatedCost: Double? = null,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class VehicleChecklistDto(
    val id: String,
    val vehicleId: String,
    val checklistType: String,
    val title: String,
    val checkedDate: String,
    val odometerKm: Double? = null,
    val goodCount: Int = 0,
    val needsCheckCount: Int = 0,
    val needsRepairCount: Int = 0,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class ChecklistItemDto(
    val id: String,
    val checklistId: String,
    val itemName: String,
    val conditionStatus: String,
    val sortOrder: Int = 0,
    val notes: String? = null
)

@Serializable
data class FuelLogDto(
    val id: String,
    val vehicleId: String,
    val refuelDate: String,
    val recordedAt: Long,
    val odometerKm: Double,
    val cumulativeDistanceKm: Double,
    val volumeLiters: Double,
    val pricePerLiter: Double,
    val totalCost: Double,
    val fuelType: String,
    val isFullTank: Boolean = true,
    val isMissedPrevious: Boolean = false,
    val calculatedKmPerLiter: Double? = null,
    val calculatedCostPerKm: Double? = null,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class NotificationSettingDto(
    val id: String,
    val vehicleId: String? = null,
    val enableApproaching: Boolean = true,
    val enableDueOverdue: Boolean = true,
    val enableDocumentExpiry: Boolean = true,
    val enableOdometerReminder: Boolean = true,
    val odometerReminderIntervalDays: Int = 14,
    val enableInspectionReminder: Boolean = true,
    val inspectionReminderIntervalDays: Int = 30,
    val preferredHour: Int = 8,
    val preferredMinute: Int = 0,
    val overdueRepeatDays: Int = 7,
    val updatedAt: Long = 0L
)

@Serializable
data class MediaAttachmentDto(
    val id: String,
    val vehicleId: String,
    val ownerType: String,
    val ownerId: String,
    val relativePath: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val sha256Hash: String? = null,
    val createdAt: Long
)

const val CURRENT_BACKUP_SCHEMA_VERSION = 2
