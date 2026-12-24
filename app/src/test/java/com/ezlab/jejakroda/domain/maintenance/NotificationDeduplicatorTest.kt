package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.NotificationDispatchLog
import com.ezlab.jejakroda.domain.model.NotificationType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationDeduplicatorTest {

    private val deduplicator = NotificationDeduplicator()
    private val now = 1_798_089_600_000L

    // TC-11: Notifikasi tidak boleh terduplikasi pada status sama
    @Test
    fun tc11_sameApproachingOrDueStatusIsNotDispatchedTwice() {
        val log = NotificationDispatchLog(
            dedupKey = "MAINTENANCE:v1:s1:2026-01-01_20000",
            vehicleId = "v1",
            notificationType = NotificationType.MAINTENANCE,
            targetId = "s1",
            lastNotifiedStatus = MaintenanceStatus.APPROACHING.name,
            lastDispatchedAt = now - 3_600_000L,
            snoozedUntil = null,
            notificationId = 1001
        )
        assertFalse(deduplicator.shouldDispatchMaintenance(MaintenanceStatus.APPROACHING, log, now, 7))
        // Naik status APPROACHING -> DUE harus dikirim!
        assertTrue(deduplicator.shouldDispatchMaintenance(MaintenanceStatus.DUE, log, now, 7))
    }

    @Test
    fun overdueRepeatsOnlyAfterCooldownDays() {
        val threeDaysAgo = now - 3 * NotificationDeduplicator.MILLIS_PER_DAY
        val eightDaysAgo = now - 8 * NotificationDeduplicator.MILLIS_PER_DAY

        val recentLog = NotificationDispatchLog(
            dedupKey = "k",
            vehicleId = "v1",
            notificationType = NotificationType.MAINTENANCE,
            targetId = "s1",
            lastNotifiedStatus = MaintenanceStatus.OVERDUE.name,
            lastDispatchedAt = threeDaysAgo,
            snoozedUntil = null,
            notificationId = 1001
        )
        assertFalse(deduplicator.shouldDispatchMaintenance(MaintenanceStatus.OVERDUE, recentLog, now, 7))

        val oldLog = recentLog.copy(lastDispatchedAt = eightDaysAgo)
        assertTrue(deduplicator.shouldDispatchMaintenance(MaintenanceStatus.OVERDUE, oldLog, now, 7))
    }

    @Test
    fun snoozedNotificationIsSuppressedUntilSnoozeExpires() {
        val snoozedLog = NotificationDispatchLog(
            dedupKey = "k",
            vehicleId = "v1",
            notificationType = NotificationType.MAINTENANCE,
            targetId = "s1",
            lastNotifiedStatus = MaintenanceStatus.APPROACHING.name,
            lastDispatchedAt = now - 3_600_000L,
            snoozedUntil = now + 2 * NotificationDeduplicator.MILLIS_PER_DAY,
            notificationId = 1001
        )
        assertFalse(deduplicator.shouldDispatchMaintenance(MaintenanceStatus.OVERDUE, snoozedLog, now, 7))
    }
}
