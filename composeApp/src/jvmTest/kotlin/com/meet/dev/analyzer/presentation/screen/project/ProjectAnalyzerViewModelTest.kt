package com.meet.dev.analyzer.presentation.screen.project

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.data.repository.project.ProjectAnalyzerRepositoryImpl
import com.meet.dev.analyzer.data.repository.project.helpers.DependencyAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.PluginAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectFileScanner
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectOverviewAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.VersionCatalogParser
import com.meet.dev.analyzer.data.repository.storage.helpers.GradleAnalyzer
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
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectAnalyzerViewModelTest {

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
    fun `ProjectAnalyzerViewModel analyzes real DevAnalyzer project path`() = runTest {
        val tempDir = TestEnvironment.createTempDir("project_vm_test")
        try {
            val prefs = TestEnvironment.createPreferenceManagers(tempDir)
            val storagePaths = TestEnvironment.createSampleStorageLayout(tempDir)
            prefs.pathPreferenceManger.saveGradleUserHomePath(storagePaths.gradleHomePath)

            val repository = ProjectAnalyzerRepositoryImpl(
                fileScanner = ProjectFileScanner(),
                versionCatalogParser = VersionCatalogParser(),
                dependencyAnalyzer = DependencyAnalyzer(),
                pluginAnalyzer = PluginAnalyzer(),
                projectOverviewAnalyzer = ProjectOverviewAnalyzer(),
                gradleAnalyzer = GradleAnalyzer(prefs.pathPreferenceManger)
            )
            val viewModel = ProjectAnalyzerViewModel(
                repository = repository,
                analyticsManager = NoOpAnalyticsManager()
            )

            val realProjectRoot = TestEnvironment.resolveRealProjectRoot()
            viewModel.handleIntent(ProjectAnalyzerIntent.SelectProject(realProjectRoot.absolutePath))
            viewModel.handleIntent(ProjectAnalyzerIntent.AnalyzeProject)

            TestEnvironment.waitUntil(timeoutMs = 30_000) {
                val state = viewModel.uiState.value
                !state.isScanning && state.projectInfo != null
            }

            val state = viewModel.uiState.value
            assertFalse(state.isScanning)
            assertNull(state.error)
            val projectInfo = assertNotNull(state.projectInfo)
            assertEquals("DevAnalyzer", projectInfo.projectOverviewInfo.projectName)
            assertTrue(projectInfo.moduleBuildFileInfos.isNotEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
