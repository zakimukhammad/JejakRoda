package com.ezlab.jejakroda.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OnboardingFlowUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun onboardingNavigatesThroughThreeSlidesAndTriggersFinish() {
        var finished = false
        composeRule.setContent {
            JejakRodaTheme(themeMode = ThemeMode.LIGHT) {
                OnboardingScreenContent(
                    uiState = OnboardingUiState(),
                    onFinish = { finished = true },
                    onErrorDismissed = {}
                )
            }
        }

        // Slide 1
        composeRule.onNodeWithText("Buku Servis Digital Pribadi").assertIsDisplayed()
        composeRule.onNodeWithText("Lanjut").performClick()

        // Slide 2
        composeRule.onNodeWithText("Pengingat Perawatan Otomatis").assertIsDisplayed()
        composeRule.onNodeWithText("Lanjut").performClick()

        // Slide 3
        composeRule.onNodeWithText("100% Offline & Data Milik Anda").assertIsDisplayed()
        composeRule.onNodeWithText("Lewati").assertDoesNotExist()
        composeRule.onNodeWithText("Mulai Sekarang").assertIsDisplayed()

        // Verifikasi tombol Pulihkan dari Backup juga tampil
        composeRule.onNodeWithText("Pulihkan dari Backup").assertIsDisplayed()

        // Uji klik Lewati di test terpisah atau panggil selesai di slide 3 (pada API <33 langsung selesai)
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            composeRule.onNodeWithText("Mulai Sekarang").performClick()
            assertTrue(finished)
        }
    }
}
