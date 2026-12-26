package com.ezlab.jejakroda.domain.model

enum class BackupFormat(val extension: String, val mimeType: String) {
    ZIP("zip", "application/zip"),
    JSON("json", "application/json")
}

enum class RestoreMode {
    MERGE,
    REPLACE_ALL
}

data class BackupSummary(
    val schemaVersion: Int,
    val appVersion: String,
    val exportedAt: Long,
    val format: BackupFormat,
    val vehicleCount: Int,
    val odometerLogCount: Int,
    val serviceRecordCount: Int,
    val scheduleCount: Int,
    val maintenanceLogCount: Int,
    val expenseCount: Int,
    val mediaCount: Int,
    val documentCount: Int = 0,
    val checklistCount: Int = 0,
    val fuelLogCount: Int = 0
)

data class RestoreResult(
    val mode: RestoreMode,
    val vehiclesRestored: Int,
    val servicesRestored: Int,
    val schedulesRestored: Int,
    val mediaRestored: Int
)
