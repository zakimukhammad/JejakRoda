package com.ezlab.jejakroda.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.ezlab.jejakroda.domain.model.NotificationChannelCategory

object NotificationChannelManager {
    const val CHANNEL_URGENT = "jejakroda_urgent"
    const val CHANNEL_REMINDER = "jejakroda_reminder"
    const val CHANNEL_DOCUMENT = "jejakroda_document"
    const val CHANNEL_HABIT = "jejakroda_habit"

    fun channelIdFor(category: NotificationChannelCategory): String = when (category) {
        NotificationChannelCategory.URGENT -> CHANNEL_URGENT
        NotificationChannelCategory.REMINDER -> CHANNEL_REMINDER
        NotificationChannelCategory.DOCUMENT -> CHANNEL_DOCUMENT
        NotificationChannelCategory.HABIT -> CHANNEL_HABIT
    }

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val channels = listOf(
            NotificationChannel(
                CHANNEL_URGENT,
                "Perawatan Mendesak",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi komponen kendaraan yang sudah jatuh tempo atau terlambat diganti."
            },
            NotificationChannel(
                CHANNEL_REMINDER,
                "Pengingat Perawatan",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifikasi komponen yang mendekati jadwal perawatan berkala."
            },
            NotificationChannel(
                CHANNEL_DOCUMENT,
                "Pajak & Dokumen",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pengingat masa berlaku STNK, pajak tahunan, dan asuransi kendaraan."
            },
            NotificationChannel(
                CHANNEL_HABIT,
                "Pengingat Rutin",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Pengingat berkala untuk mencatat odometer dan pemeriksaan rutin kendaraan."
            }
        )
        manager.createNotificationChannels(channels)
    }
}
