package com.ezlab.jejakroda.domain.usecase.notification

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.maintenance.MaintenanceCalculationEngine
import com.ezlab.jejakroda.domain.maintenance.NotificationDeduplicator
import com.ezlab.jejakroda.domain.model.MaintenanceStatus
import com.ezlab.jejakroda.domain.model.NotificationCandidate
import com.ezlab.jejakroda.domain.model.NotificationChannelCategory
import com.ezlab.jejakroda.domain.model.NotificationDispatchLog
import com.ezlab.jejakroda.domain.model.NotificationSetting
import com.ezlab.jejakroda.domain.model.NotificationType
import com.ezlab.jejakroda.domain.model.TriggerSource
import com.ezlab.jejakroda.domain.repository.MaintenanceRepository
import com.ezlab.jejakroda.domain.repository.NotificationDispatcher
import com.ezlab.jejakroda.domain.repository.NotificationRepository
import com.ezlab.jejakroda.domain.repository.PreferencesRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.roundToLong

class ObserveNotificationSettingsUseCase(
    private val notificationRepository: NotificationRepository
) {
    operator fun invoke(): Flow<NotificationSetting> = notificationRepository.observeGlobalSettings()
}

class UpdateNotificationSettingsUseCase(
    private val notificationRepository: NotificationRepository,
    private val notificationDispatcher: NotificationDispatcher,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(setting: NotificationSetting): AppResult<Unit> {
        val updated = setting.copy(updatedAt = dateTimeProvider.nowMillis())
        val result = notificationRepository.saveSettings(updated)
        if (result is AppResult.Success) {
            notificationDispatcher.schedulePeriodicCheck(updated.preferredHour, updated.preferredMinute)
        }
        return result
    }
}

class SnoozeReminderUseCase(
    private val notificationRepository: NotificationRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(vehicleId: String, scheduleId: String, days: Int = 3): AppResult<Unit> {
        val until = dateTimeProvider.nowMillis() + days.coerceAtLeast(1) * NotificationDeduplicator.MILLIS_PER_DAY
        return notificationRepository.snoozeTarget(vehicleId, scheduleId, until)
    }
}

class EvaluateAndDispatchRemindersUseCase(
    private val vehicleRepository: VehicleRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val preferencesRepository: PreferencesRepository,
    private val notificationRepository: NotificationRepository,
    private val notificationDispatcher: NotificationDispatcher,
    private val engine: MaintenanceCalculationEngine,
    private val deduplicator: NotificationDeduplicator,
    private val dateTimeProvider: DateTimeProvider
) {
    /**
     * Mengevaluasi seluruh jadwal perawatan aktif dan mengirim notifikasi lokal yang lolos anti-duplikasi.
     * Mengembalikan jumlah notifikasi yang berhasil dikirim.
     */
    suspend operator fun invoke(vehicleIdFilter: String? = null): Int {
        if (!notificationDispatcher.hasNotificationPermission()) return 0

        val settings = notificationRepository.getGlobalSettings()
        val prefs = preferencesRepository.observePreferences().first()
        val vehicles = vehicleRepository.observeVehicles(includeArchived = false).first()
            .filter { vehicleIdFilter == null || it.id == vehicleIdFilter }
        val vehiclesById = vehicles.associateBy { it.id }
        val schedules = maintenanceRepository.observeSchedules(vehicleIdFilter).first()
            .filter { it.isReminderEnabled && it.isActive }

        val today = dateTimeProvider.today()
        val nowMillis = dateTimeProvider.nowMillis()
        var dispatchedCount = 0

        for (schedule in schedules) {
            val vehicle = vehiclesById[schedule.vehicleId] ?: continue
            val eval = engine.evaluateSchedule(vehicle, schedule, today, prefs)

            val allowedBySetting = when (eval.status) {
                MaintenanceStatus.NORMAL -> false
                MaintenanceStatus.APPROACHING -> settings.enableApproaching
                MaintenanceStatus.DUE,
                MaintenanceStatus.OVERDUE -> settings.enableDueOverdue
            }
            if (!allowedBySetting) continue

            val dedupKey = deduplicator.buildMaintenanceDedupKey(schedule)
            val existingLog = notificationRepository.getDispatchLog(dedupKey)
            val shouldSend = deduplicator.shouldDispatchMaintenance(
                candidateStatus = eval.status,
                existingLog = existingLog,
                nowMillis = nowMillis,
                overdueRepeatDays = settings.overdueRepeatDays
            )
            if (!shouldSend) continue

            val channel = when (eval.status) {
                MaintenanceStatus.DUE, MaintenanceStatus.OVERDUE -> NotificationChannelCategory.URGENT
                else -> NotificationChannelCategory.REMINDER
            }
            val title = when (eval.status) {
                MaintenanceStatus.OVERDUE -> "Jejak Roda - ${schedule.customName} Terlambat!"
                MaintenanceStatus.DUE -> "Jejak Roda - Waktunya ${schedule.customName}!"
                else -> "Jejak Roda - ${schedule.customName} Segera Jatuh Tempo"
            }
            val body = buildString {
                append(vehicle.name)
                when (eval.triggerSource) {
                    TriggerSource.TIME -> {
                        val days = eval.remainingDays ?: 0L
                        if (days < 0L) append(" sudah melewati jadwal waktu ${abs(days)} hari.")
                        else if (days == 0L) append(" mencapai jadwal waktu perawatan hari ini.")
                        else append(" tinggal $days hari lagi menuju jadwal perawatan.")
                    }
                    else -> {
                        val remKm = eval.remainingKm?.roundToLong() ?: 0L
                        if (remKm < 0L) append(" sudah melewati target sejauh ${abs(remKm)} km.")
                        else if (remKm == 0L) append(" sudah mencapai target kilometer perawatan.")
                        else append(" tersisa $remKm km lagi sebelum jadwal perawatan.")
                    }
                }
                append(" Segera jadwalkan pemeriksaan atau penggantian.")
            }

            val notifId = deduplicator.stableNotificationId(schedule.id)
            val candidate = NotificationCandidate(
                dedupKey = dedupKey,
                vehicleId = vehicle.id,
                targetId = schedule.id,
                notificationId = notifId,
                type = NotificationType.MAINTENANCE,
                channel = channel,
                statusName = eval.status.name,
                title = title,
                body = body,
                deepLinkUri = "jejakroda://schedule/${schedule.id}"
            )

            if (notificationDispatcher.dispatch(candidate)) {
                notificationRepository.recordDispatch(
                    NotificationDispatchLog(
                        dedupKey = dedupKey,
                        vehicleId = vehicle.id,
                        notificationType = NotificationType.MAINTENANCE,
                        targetId = schedule.id,
                        lastNotifiedStatus = eval.status.name,
                        lastDispatchedAt = nowMillis,
                        snoozedUntil = null,
                        notificationId = notifId
                    )
                )
                dispatchedCount++
            }
        }
        return dispatchedCount
    }
}
