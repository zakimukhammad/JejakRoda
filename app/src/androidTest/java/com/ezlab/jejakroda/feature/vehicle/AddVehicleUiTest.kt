package com.ezlab.jejakroda.feature.vehicle

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.ThemeMode
import com.ezlab.jejakroda.domain.model.VehicleType
import org.junit.Rule
import org.junit.Test

class AddVehicleUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun selectingBicycleHidesMotorVehicleOnlyFields() {
        composeRule.setContent {
            JejakRodaTheme(themeMode = ThemeMode.LIGHT) {
                var state by remember { mutableStateOf(VehicleFormUiState(vehicleType = VehicleType.CAR)) }
                VehicleFormScreenContent(
                    uiState = state,
                    snackbarHostState = remember { SnackbarHostState() },
                    onBackClick = {},
                    onVehicleTypeChanged = { state = state.copy(vehicleType = it) },
                    onNameChanged = {},
                    onBrandChanged = {},
                    onModelChanged = {},
                    onYearChanged = {},
                    onLicensePlateChanged = {},
                    onVinChanged = {},
                    onEngineNumberChanged = {},
                    onInitialOdometerChanged = {},
                    onNotesChanged = {},
                    onIsPrimaryChanged = {},
                    onPickGallery = {},
                    onTakePhoto = {},
                    onRemovePhoto = {},
                    onSubmit = {}
                )
            }
        }

        // Mobil menampilkan Nomor Mesin & Nomor Polisi
        composeRule.onNodeWithText("Nomor Mesin (Opsional)").assertIsDisplayed()
        composeRule.onNodeWithText("Nomor Polisi (Opsional)").assertIsDisplayed()

        // Pilih Sepeda -> field mesin & plat tidak tampil
        composeRule.onNodeWithText("Sepeda").performClick()
        composeRule.onNodeWithText("Nomor Mesin (Opsional)").assertDoesNotExist()
        composeRule.onNodeWithText("Nomor Polisi (Opsional)").assertDoesNotExist()
    }
}
