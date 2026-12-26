package com.ezlab.jejakroda.data.backup

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.BackupErrorReason
import java.security.MessageDigest

class BackupValidator {

    fun validatePayload(payload: BackupPayloadDto): AppError.BackupInvalid? {
        if (payload.schemaVersion < 1 || payload.schemaVersion > CURRENT_BACKUP_SCHEMA_VERSION) {
            return AppError.BackupInvalid(
                reason = BackupErrorReason.UNSUPPORTED_SCHEMA_VERSION,
                detail = "Versi skema backup (${payload.schemaVersion}) tidak didukung oleh versi aplikasi ini."
            )
        }

        val data = payload.data
        val vehicleIds = data.vehicles.map { it.id }.toSet()
        if (data.vehicles.any { it.id.isBlank() }) {
            return AppError.BackupInvalid(
                reason = BackupErrorReason.INTEGRITY_VIOLATION,
                detail = "Terdapat kendaraan dengan UUID kosong."
            )
        }
        if (data.odometerLogs.any { it.id.isBlank() || it.vehicleId !in vehicleIds }) {
            return AppError.BackupInvalid(
                reason = BackupErrorReason.INTEGRITY_VIOLATION,
                detail = "Referensi kendaraan pada catatan odometer tidak valid."
            )
        }
        if (data.serviceRecords.any { it.id.isBlank() || it.vehicleId !in vehicleIds }) {
            return AppError.BackupInvalid(
                reason = BackupErrorReason.INTEGRITY_VIOLATION,
                detail = "Referensi kendaraan pada riwayat servis tidak valid."
            )
        }
        if (data.maintenanceSchedules.any { it.id.isBlank() || it.vehicleId !in vehicleIds }) {
            return AppError.BackupInvalid(
                reason = BackupErrorReason.INTEGRITY_VIOLATION,
                detail = "Referensi kendaraan pada jadwal perawatan tidak valid."
            )
        }
        if (data.vehicleDocuments.any { it.id.isBlank() || it.vehicleId !in vehicleIds }) {
            return AppError.BackupInvalid(
                reason = BackupErrorReason.INTEGRITY_VIOLATION,
                detail = "Referensi kendaraan pada dokumen kendaraan tidak valid."
            )
        }
        val checklistIds = data.vehicleChecklists.map { it.id }.toSet()
        if (data.vehicleChecklists.any { it.id.isBlank() || it.vehicleId !in vehicleIds }) {
            return AppError.BackupInvalid(
                reason = BackupErrorReason.INTEGRITY_VIOLATION,
                detail = "Referensi kendaraan pada checklist pemeriksaan tidak valid."
            )
        }
        if (data.checklistItems.any { it.id.isBlank() || it.checklistId !in checklistIds }) {
            return AppError.BackupInvalid(
                reason = BackupErrorReason.INTEGRITY_VIOLATION,
                detail = "Referensi sesi pada item checklist tidak valid."
            )
        }
        if (data.fuelLogs.any { it.id.isBlank() || it.vehicleId !in vehicleIds }) {
            return AppError.BackupInvalid(
                reason = BackupErrorReason.INTEGRITY_VIOLATION,
                detail = "Referensi kendaraan pada catatan BBM tidak valid."
            )
        }
        if (data.mediaAttachments.any { !isSafeRelativePath(it.relativePath) }) {
            return AppError.BackupInvalid(
                reason = BackupErrorReason.UNSAFE_ZIP_PATH,
                detail = "Path lampiran media dalam file backup tidak aman."
            )
        }
        return null
    }

    fun isSafeZipEntryName(entryName: String): Boolean {
        if (entryName.isBlank()) return false
        if (entryName.startsWith("/") || entryName.startsWith("\\")) return false
        if (entryName.contains("..") || entryName.contains(":")) return false
        return true
    }

    fun isSafeRelativePath(relativePath: String): Boolean {
        return isSafeZipEntryName(relativePath) && !relativePath.contains("\\")
    }

    fun verifySha256(bytes: ByteArray, expectedHex: String): Boolean {
        return computeSha256(bytes).equals(expectedHex, ignoreCase = true)
    }

    fun computeSha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val MAX_EXTRACTED_BYTES: Long = 500L * 1024L * 1024L // 500 MB anti-ZipBomb
    }
}
