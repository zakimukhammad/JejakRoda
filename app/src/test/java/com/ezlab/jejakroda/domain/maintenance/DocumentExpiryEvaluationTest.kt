package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.DocumentExpiryStatus
import com.ezlab.jejakroda.domain.model.DocumentType
import com.ezlab.jejakroda.domain.model.NotificationDispatchLog
import com.ezlab.jejakroda.domain.model.NotificationType
import com.ezlab.jejakroda.domain.model.VehicleDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DocumentExpiryEvaluationTest {

    private val evaluator = DocumentExpiryEvaluator()
    private val deduplicator = NotificationDeduplicator()
    private val today = LocalDate.of(2026, 12, 26)

    private fun sampleDoc(
        expiryDate: LocalDate,
        reminderDaysBefore: Int = 30
    ) = VehicleDocument(
        id = "doc-tax-1",
        vehicleId = "veh-1",
        documentType = DocumentType.VEHICLE_TAX,
        title = "Pajak Tahunan",
        expiryDate = expiryDate,
        reminderDaysBefore = reminderDaysBefore
    )

    @Test
    fun activeWhenMoreThanReminderThresholdDaysRemain() {
        val eval = evaluator.evaluate(sampleDoc(today.plusDays(45)), today)
        assertEquals(DocumentExpiryStatus.ACTIVE, eval.status)
        assertEquals(45L, eval.remainingDays)
    }

    @Test
    fun expiringSoonAtH30AndH7() {
        val h30 = evaluator.evaluate(sampleDoc(today.plusDays(30)), today)
        assertEquals(DocumentExpiryStatus.EXPIRING_SOON, h30.status)
        assertEquals(30L, h30.remainingDays)
        assertEquals("EXPIRING_30D", deduplicator.documentMilestoneStage(h30.status, h30.remainingDays))

        val h7 = evaluator.evaluate(sampleDoc(today.plusDays(7)), today)
        assertEquals(DocumentExpiryStatus.EXPIRING_SOON, h7.status)
        assertEquals(7L, h7.remainingDays)
        assertEquals("EXPIRING_7D", deduplicator.documentMilestoneStage(h7.status, h7.remainingDays))
    }

    @Test
    fun dueTodayWhenExpiryMatchesToday() {
        val eval = evaluator.evaluate(sampleDoc(today), today)
        assertEquals(DocumentExpiryStatus.DUE_TODAY, eval.status)
        assertEquals(0L, eval.remainingDays)
        assertEquals("DUE_TODAY", deduplicator.documentMilestoneStage(eval.status, eval.remainingDays))
    }

    @Test
    fun expiredWhenExpiryIsInThePast() {
        val eval = evaluator.evaluate(sampleDoc(today.minusDays(5)), today)
        assertEquals(DocumentExpiryStatus.EXPIRED, eval.status)
        assertEquals(-5L, eval.remainingDays)
    }

    @Test
    fun deduplicationEscalatesFromH30ToH7ToDueTodayToExpiredWithoutSpam() {
        val now = 1_800_000_000_000L
        val doc = sampleDoc(today.plusDays(25))
        val key = deduplicator.buildDocumentDedupKey(doc)

        // First H-25 dispatch allowed
        assertTrue(deduplicator.shouldDispatchDocument(DocumentExpiryStatus.EXPIRING_SOON, 25, null, now, 7))

        val logH30 = NotificationDispatchLog(
            dedupKey = key,
            vehicleId = doc.vehicleId,
            notificationType = NotificationType.DOCUMENT,
            targetId = doc.id,
            lastNotifiedStatus = "EXPIRING_30D",
            lastDispatchedAt = now,
            notificationId = 1001
        )
        // Same stage H-20 suppressed
        assertFalse(deduplicator.shouldDispatchDocument(DocumentExpiryStatus.EXPIRING_SOON, 20, logH30, now + 1000, 7))
        // Escalation to H-7 allowed
        assertTrue(deduplicator.shouldDispatchDocument(DocumentExpiryStatus.EXPIRING_SOON, 7, logH30, now + 1000, 7))

        val logExpired = logH30.copy(lastNotifiedStatus = "EXPIRED", lastDispatchedAt = now)
        // Expired repeat blocked before 7 days
        assertFalse(
            deduplicator.shouldDispatchDocument(
                DocumentExpiryStatus.EXPIRED, -3, logExpired, now + 3 * NotificationDeduplicator.MILLIS_PER_DAY, 7
            )
        )
        // Expired repeat allowed after 7 days
        assertTrue(
            deduplicator.shouldDispatchDocument(
                DocumentExpiryStatus.EXPIRED, -8, logExpired, now + 7 * NotificationDeduplicator.MILLIS_PER_DAY, 7
            )
        )
    }

    @Test
    fun renewingDocumentGeneratesNewDedupKeyCycle() {
        val oldDoc = sampleDoc(LocalDate.of(2026, 12, 31))
        val renewedDoc = oldDoc.copy(expiryDate = LocalDate.of(2027, 12, 31))
        assertNotEquals(
            deduplicator.buildDocumentDedupKey(oldDoc),
            deduplicator.buildDocumentDedupKey(renewedDoc)
        )
    }
}
