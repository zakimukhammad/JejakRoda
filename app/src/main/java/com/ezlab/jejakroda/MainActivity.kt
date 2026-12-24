package com.ezlab.jejakroda

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.core.navigation.JejakRodaNavHost
import com.ezlab.jejakroda.domain.model.AppPreferences
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val observeAppPreferencesUseCase: ObserveAppPreferencesUseCase by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val preferences by observeAppPreferencesUseCase()
                .collectAsStateWithLifecycle(initialValue = AppPreferences())

            JejakRodaTheme(themeMode = preferences.themeMode) {
                JejakRodaNavHost()
            }
        }
    }
}
