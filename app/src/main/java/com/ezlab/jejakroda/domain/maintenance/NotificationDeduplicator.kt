package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.MaintenanceSchedule
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.NotificationDispatchLog
import com.ezlab.jejakroda.domain.model.NotificationType

class NotificationDeduplicator {

    fun buildMaintenanceDedupKey(schedule: MaintenanceSchedule): String {
        val datePart = schedule.lastDoneDate?.toString() ?: "INIT"
        val kmPart = schedule.lastDoneCumulativeKm?.toLong() ?: 0L
        val cycleKey = "${datePart}_$kmPart"
        return "${NotificationType.MAINTENANCE.name}:${schedule.vehicleId}:${schedule.id}:$cycleKey"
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
