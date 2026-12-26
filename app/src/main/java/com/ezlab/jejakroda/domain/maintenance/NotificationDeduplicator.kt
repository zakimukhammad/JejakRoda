package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.DocumentExpiryStatus
import com.ezlab.jejakroda.domain.model.MaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.NotificationDispatchLog
import com.ezlab.jejakroda.domain.model.NotificationType
import com.ezlab.jejakroda.domain.model.VehicleDocument

class NotificationDeduplicator {

    fun buildMaintenanceDedupKey(schedule: MaintenanceSchedule): String {
        val datePart = schedule.lastDoneDate?.toString() ?: "INIT"
        val kmPart = schedule.lastDoneCumulativeKm?.toLong() ?: 0L
        val cycleKey = "${datePart}_$kmPart"
        return "${NotificationType.MAINTENANCE.name}:${schedule.vehicleId}:${schedule.id}:$cycleKey"
    }

    fun buildDocumentDedupKey(document: VehicleDocument): String {
        return "${NotificationType.DOCUMENT.name}:${document.vehicleId}:${document.id}:${document.expiryDate}"
    }

    /**
     * Milestone status dokumen untuk anti-duplikasi & eskalasi bertingkat:
     * - EXPIRING_30D (sisa > 7 hari dan <= reminderDaysBefore)
     * - EXPIRING_7D  (sisa 1..7 hari)
     * - DUE_TODAY    (sisa 0 hari)
     * - EXPIRED      (sisa < 0 hari, dapat diulang sesuai overdueRepeatDays)
     */
    fun documentMilestoneStage(status: DocumentExpiryStatus, remainingDays: Long): String {
        return when (status) {
            DocumentExpiryStatus.ACTIVE -> "ACTIVE"
            DocumentExpiryStatus.EXPIRING_SOON -> if (remainingDays <= 7L) "EXPIRING_7D" else "EXPIRING_30D"
            DocumentExpiryStatus.DUE_TODAY -> "DUE_TODAY"
            DocumentExpiryStatus.EXPIRED -> "EXPIRED"
        }
    }

    private fun documentStageRank(stage: String): Int = when (stage) {
        "EXPIRING_30D" -> 1
        "EXPIRING_7D" -> 2
        "DUE_TODAY" -> 3
        "EXPIRED" -> 4
        else -> 0
    }

    fun shouldDispatchDocument(
        status: DocumentExpiryStatus,
        remainingDays: Long,
        existingLog: NotificationDispatchLog?,
        nowMillis: Long,
        overdueRepeatDays: Int
    ): Boolean {
        if (status == DocumentExpiryStatus.ACTIVE) return false
        if (existingLog == null) return true

        val snoozedUntil = existingLog.snoozedUntil
        if (snoozedUntil != null && nowMillis < snoozedUntil) {
            return false
        }

        val candidateStage = documentMilestoneStage(status, remainingDays)
        val candidateRank = documentStageRank(candidateStage)
        val lastRank = documentStageRank(existingLog.lastNotifiedStatus)

        if (candidateRank > lastRank) {
            return true
        }

        if (candidateStage == "EXPIRED" && existingLog.lastNotifiedStatus == "EXPIRED") {
            val cooldownMillis = overdueRepeatDays.coerceAtLeast(1) * MILLIS_PER_DAY
            return (nowMillis - existingLog.lastDispatchedAt) >= cooldownMillis
        }

        return false
    }

    fun stableNotificationId(targetId: String): Int {
        return (targetId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1000)
    }

    /**
     * Menentukan apakah notifikasi boleh dikirim sesuai aturan anti-duplikasi & cooldown:
     * - Belum pernah dikirim -> KIRIM
     * - Sedang di-snooze -> LEWATI
     * - Status naik tingkat (mis. APPROACHING -> DUE atau DUE -> OVERDUE) -> KIRIM
     * - Status sama APPROACHING / DUE -> LEWATI (anti-spam)
     * - Status sama OVERDUE -> KIRIM ULANG hanya jika sudah melewati overdueRepeatDays
     */
    fun shouldDispatchMaintenance(
        candidateStatus: MaintenanceStatus,
        existingLog: NotificationDispatchLog?,
        nowMillis: Long,
        overdueRepeatDays: Int
    ): Boolean {
        if (candidateStatus == MaintenanceStatus.NORMAL) return false
        if (existingLog == null) return true

        val snoozedUntil = existingLog.snoozedUntil
        if (snoozedUntil != null && nowMillis < snoozedUntil) {
            return false
        }

        val lastStatus = runCatching { MaintenanceStatus.valueOf(existingLog.lastNotifiedStatus) }
            .getOrNull() ?: return true

        if (candidateStatus.severityRank > lastStatus.severityRank) {
            return true
        }

        if (candidateStatus == MaintenanceStatus.OVERDUE && lastStatus == MaintenanceStatus.OVERDUE) {
            val cooldownMillis = overdueRepeatDays.coerceAtLeast(1) * MILLIS_PER_DAY
            return (nowMillis - existingLog.lastDispatchedAt) >= cooldownMillis
        }

        return false
    }

    companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
