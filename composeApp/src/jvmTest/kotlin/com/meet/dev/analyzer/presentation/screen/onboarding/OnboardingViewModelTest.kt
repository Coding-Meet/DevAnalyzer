package com.meet.dev.analyzer.presentation.screen.onboarding

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.utility.analytics.NoOpAnalyticsManager
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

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
    fun `OnboardingViewModel navigates pages and persists completion`() = runTest {
        val tempDir = TestEnvironment.createTempDir("onboarding_vm_test")
        try {
            val prefs = TestEnvironment.createPreferenceManagers(tempDir)
            val viewModel = OnboardingViewModel(
                appPreferenceManager = prefs.appPreferenceManager,
                analyticsManager = NoOpAnalyticsManager()
            )

            assertEquals(0, viewModel.uiState.value.currentPage)
            viewModel.onIntent(OnboardingUiIntent.NextPage)
            assertEquals(1, viewModel.uiState.value.currentPage)
            assertTrue(viewModel.uiState.value.canGoBack)

            viewModel.onIntent(OnboardingUiIntent.PreviousPage)
            assertEquals(0, viewModel.uiState.value.currentPage)

            val effectDeferred = async(start = CoroutineStart.UNDISPATCHED) {
                viewModel.effect.first()
            }
            viewModel.onIntent(OnboardingUiIntent.Complete)

            TestEnvironment.waitUntil { effectDeferred.isCompleted }
            assertEquals(OnboardingUiEffect.NavigateToMain, effectDeferred.await())
            assertTrue(prefs.appPreferenceManager.isOnboardingDone.first())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
