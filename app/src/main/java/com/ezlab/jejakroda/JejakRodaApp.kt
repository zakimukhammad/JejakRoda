package com.ezlab.jejakroda

import android.app.Application
import com.ezlab.jejakroda.core.di.allAppModules
import com.ezlab.jejakroda.core.notification.NotificationChannelManager
import com.ezlab.jejakroda.domain.repository.NotificationDispatcher
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import timber.log.Timber

class JejakRodaApp : Application() {

    private val notificationDispatcher: NotificationDispatcher by inject()

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.INFO else Level.NONE)
            androidContext(this@JejakRodaApp)
            workManagerFactory()
            modules(allAppModules)
        }

        NotificationChannelManager.createChannels(this)
        notificationDispatcher.schedulePeriodicCheck(preferredHour = 8, preferredMinute = 0)
    }
}
