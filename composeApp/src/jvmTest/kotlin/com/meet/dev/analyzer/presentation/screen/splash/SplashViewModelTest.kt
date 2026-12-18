package com.meet.dev.analyzer.presentation.screen.splash

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.presentation.navigation.AppRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `SplashViewModel navigates to Onboarding when onboarding is not done`() = runTest {
        val tempDir = TestEnvironment.createTempDir("splash_vm_test")
        try {
            val prefs = TestEnvironment.createPreferenceManagers(tempDir)
            prefs.appPreferenceManager.saveOnboardingDone(false)

            val viewModel = SplashViewModel(prefs.appPreferenceManager)
            val effectDeferred = async {
                withTimeout(10_000) {
                    viewModel.effect.first()
                }
            }

            val effect = effectDeferred.await()
            val completed = assertIs<SplashEffect.OnSplashCompleted>(effect)
            assertEquals(AppRoute.Onboarding, completed.appRoute)
            assertEquals(1f, viewModel.uiState.value.progress)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
