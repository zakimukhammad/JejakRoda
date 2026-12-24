package com.ezlab.jejakroda.core.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.ezlab.jejakroda.MainActivity
import com.ezlab.jejakroda.R
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.domain.model.NotificationCandidate
import com.ezlab.jejakroda.domain.repository.NotificationDispatcher
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class AndroidNotificationDispatcher(
    private val context: Context,
    private val logger: AppLogger
) : NotificationDispatcher {

    override fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    override fun dispatch(candidate: NotificationCandidate): Boolean {
        if (!hasNotificationPermission()) return false

        return runCatching {
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(candidate.deepLinkUri),
                context,
                MainActivity::class.java
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                candidate.notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(
                context,
                NotificationChannelManager.channelIdFor(candidate.channel)
            )
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle(candidate.title)
                .setContentText(candidate.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(candidate.body))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(candidate.notificationId, notification)
            true
        }.onFailure {
            logger.e(TAG, "Gagal mengirim notifikasi lokal ${candidate.targetId}", it)
        }.getOrDefault(false)
    }

    override fun schedulePeriodicCheck(preferredHour: Int, preferredMinute: Int) {
        val now = LocalDateTime.now()
        var nextRun = now.withHour(preferredHour.coerceIn(0, 23))
            .withMinute(preferredMinute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusHours(12)
        }
        val initialDelayMinutes = Duration.between(now, nextRun).toMinutes().coerceAtLeast(1L)

        val request = PeriodicWorkRequestBuilder<MaintenanceCheckWorker>(
            12,
            TimeUnit.HOURS,
            1,
            TimeUnit.HOURS
        )
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(false).build())
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            MaintenanceCheckWorker.UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    companion object {
        private const val TAG = "AndroidNotification"
    }
}
