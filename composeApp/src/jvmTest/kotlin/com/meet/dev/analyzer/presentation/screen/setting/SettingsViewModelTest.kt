package com.meet.dev.analyzer.presentation.screen.setting

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.data.repository.setting.SettingsRepositoryImpl
import com.meet.dev.analyzer.utility.analytics.NoOpAnalyticsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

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
    fun `SettingsViewModel updates and validates real paths`() = runTest {
        val tempDir = TestEnvironment.createTempDir("settings_vm_test")
        try {
            val prefs = TestEnvironment.createPreferenceManagers(tempDir)
            val storagePaths = TestEnvironment.createSampleStorageLayout(tempDir)
            val repository = SettingsRepositoryImpl(
                pathPreferenceManger = prefs.pathPreferenceManger,
                appPreferenceManager = prefs.appPreferenceManager
            )
            val viewModel = SettingsViewModel(
                settingsRepository = repository,
                analyticsManager = NoOpAnalyticsManager()
            )

            viewModel.onIntent(SettingsUiIntent.UpdateAndroidSdkPath(storagePaths.sdkPath))
            viewModel.onIntent(SettingsUiIntent.UpdateGradleHomePath(storagePaths.gradleHomePath))
            viewModel.onIntent(SettingsUiIntent.UpdateKonanFolderPath(storagePaths.konanPath))
            viewModel.onIntent(SettingsUiIntent.UpdateAvdLocationPath(storagePaths.avdPath))

            TestEnvironment.waitUntil {
                viewModel.pathSettingsState.value.sdkPath == storagePaths.sdkPath &&
                    viewModel.pathSettingsState.value.gradleHomePath == storagePaths.gradleHomePath &&
                    viewModel.pathSettingsState.value.konanFolderPath == storagePaths.konanPath &&
                    viewModel.pathSettingsState.value.avdLocationPath == storagePaths.avdPath
            }

            val state = viewModel.pathSettingsState.value
            assertEquals(storagePaths.sdkPath, state.sdkPath)
            assertEquals(storagePaths.gradleHomePath, state.gradleHomePath)
            assertEquals(storagePaths.konanPath, state.konanFolderPath)
            assertEquals(storagePaths.avdPath, state.avdLocationPath)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
