package com.ezlab.jejakroda.feature.onboarding

import app.cash.turbine.test
import com.ezlab.jejakroda.domain.repository.PreferencesRepository
import com.ezlab.jejakroda.domain.usecase.preferences.CompleteOnboardingUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var viewModel: OnboardingViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        preferencesRepository = mockk(relaxed = true)
        viewModel = OnboardingViewModel(CompleteOnboardingUseCase(preferencesRepository))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onFinishOnboardingMarksCompletedAndEmitsNavigateEffect() = runTest {
        coEvery { preferencesRepository.setOnboardingCompleted(true) } returns Unit

        viewModel.effects.test {
            viewModel.onFinishOnboarding()
            advanceUntilIdle()

            assertEquals(OnboardingUiEffect.NavigateToDashboard, awaitItem())
            assertFalse(viewModel.uiState.value.isSubmitting)
            assertNull(viewModel.uiState.value.errorMessage)
            coVerify(exactly = 1) { preferencesRepository.setOnboardingCompleted(true) }
        }
    }

    @Test
    fun onFinishOnboardingSetsErrorMessageWhenSaveFails() = runTest {
        coEvery { preferencesRepository.setOnboardingCompleted(true) } throws IllegalStateException("IO error")

        viewModel.onFinishOnboarding()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isSubmitting)
        assertNotNull(viewModel.uiState.value.errorMessage)
    }
}
