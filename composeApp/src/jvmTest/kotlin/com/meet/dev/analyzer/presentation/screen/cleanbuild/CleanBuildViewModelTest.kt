package com.meet.dev.analyzer.presentation.screen.cleanbuild

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.data.repository.cleanbuild.CleanBuildRepositoryImpl
import com.meet.dev.analyzer.data.repository.setting.SettingsRepositoryImpl
import com.meet.dev.analyzer.utility.analytics.NoOpAnalyticsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CleanBuildViewModelTest {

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
    fun `CleanBuildViewModel scans real workspace and selects build module without deleting`() = runTest {
        val tempDir = TestEnvironment.createTempDir("cleanbuild_vm_test")
        try {
            val prefs = TestEnvironment.createPreferenceManagers(tempDir)
            val workspaceDir = File(tempDir, "projects").apply { mkdirs() }
            TestEnvironment.createSampleGradleProject(workspaceDir, "CleanableProject")

            val settingsRepo = SettingsRepositoryImpl(
                pathPreferenceManger = prefs.pathPreferenceManger,
                appPreferenceManager = prefs.appPreferenceManager
            )
            val viewModel = CleanBuildViewModel(
                cleanBuildRepository = CleanBuildRepositoryImpl(),
                settingsRepository = settingsRepo,
                analyticsManager = NoOpAnalyticsManager()
            )

            viewModel.handleIntent(CleanBuildIntent.OnPathSelected(workspaceDir.absolutePath))
            viewModel.handleIntent(CleanBuildIntent.OnAnalyzeProjects)

            TestEnvironment.waitUntil {
                val state = viewModel.uiState.value
                !state.isAnalyzing && state.projectBuildInfoList.isNotEmpty()
            }

            val scannedState = viewModel.uiState.value
            assertFalse(scannedState.isAnalyzing)
            assertEquals(1, scannedState.projectBuildInfoList.size)
            val project = scannedState.projectBuildInfoList.first()
            assertEquals("CleanableProject", project.projectName)
            assertTrue(project.modules.isNotEmpty())

            val targetBuildPath = project.modules.first().path
            assertTrue(File(targetBuildPath).exists())

            viewModel.handleIntent(
                CleanBuildIntent.OnModuleSelectionChange(
                    uniqueId = project.uniqueId,
                    moduleIndex = 0,
                    isSelected = true
                )
            )
            assertTrue(viewModel.uiState.value.projectBuildInfoList.first().modules.first().isSelected)
            assertTrue(File(targetBuildPath).exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
