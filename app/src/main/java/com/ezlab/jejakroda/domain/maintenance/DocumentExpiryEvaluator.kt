package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.DocumentEvaluation
import com.ezlab.jejakroda.domain.model.DocumentExpiryStatus
import com.ezlab.jejakroda.domain.model.VehicleDocument
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class DocumentExpiryEvaluator {

    fun evaluate(document: VehicleDocument, today: LocalDate): DocumentEvaluation {
        val remainingDays = ChronoUnit.DAYS.between(today, document.expiryDate)
        val threshold = document.reminderDaysBefore.coerceAtLeast(0).toLong()
        val status = when {
            remainingDays < 0L -> DocumentExpiryStatus.EXPIRED
            remainingDays == 0L -> DocumentExpiryStatus.DUE_TODAY
            remainingDays <= threshold -> DocumentExpiryStatus.EXPIRING_SOON
            else -> DocumentExpiryStatus.ACTIVE
        }
        return DocumentEvaluation(
            status = status,
            remainingDays = remainingDays
        )
    }
}
