package com.meet.dev.analyzer.presentation.screen.workspace

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.data.repository.project.helpers.DependencyAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.PluginAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectFileScanner
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectOverviewAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.VersionCatalogParser
import com.meet.dev.analyzer.data.repository.setting.SettingsRepositoryImpl
import com.meet.dev.analyzer.data.repository.storage.helpers.AndroidSdkAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.AvdAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.GradleAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.KonanAnalyzer
import com.meet.dev.analyzer.data.repository.workspace.WorkspaceRepositoryImpl
import com.meet.dev.analyzer.utility.analytics.NoOpAnalyticsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class WorkspaceViewModelTest {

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
    fun `WorkspaceViewModel adds real workspace path and analyzes projects`() = runTest {
        val tempDir = TestEnvironment.createTempDir("workspace_vm_test")
        try {
            val prefs = TestEnvironment.createPreferenceManagers(tempDir)
            val storagePaths = TestEnvironment.createSampleStorageLayout(tempDir)
            val workspaceDir = File(tempDir, "workspace").apply { mkdirs() }
            TestEnvironment.createSampleGradleProject(workspaceDir, "VmWorkspaceProject")

            prefs.pathPreferenceManger.saveSdkPath(storagePaths.sdkPath)
            prefs.pathPreferenceManger.saveGradleUserHomePath(storagePaths.gradleHomePath)
            prefs.pathPreferenceManger.saveKonanFolderPath(storagePaths.konanPath)
            prefs.pathPreferenceManger.saveAvdLocationPath(storagePaths.avdPath)

            val workspaceRepository = WorkspaceRepositoryImpl(
                projectFileScanner = ProjectFileScanner(),
                versionCatalogParser = VersionCatalogParser(),
                projectOverviewAnalyzer = ProjectOverviewAnalyzer(),
                androidSdkAnalyzer = AndroidSdkAnalyzer(prefs.pathPreferenceManger),
                gradleAnalyzer = GradleAnalyzer(prefs.pathPreferenceManger),
                konanAnalyzer = KonanAnalyzer(prefs.pathPreferenceManger),
                avdAnalyzer = AvdAnalyzer(prefs.pathPreferenceManger),
                dependencyAnalyzer = DependencyAnalyzer(),
                pluginAnalyzer = PluginAnalyzer()
            )
            val settingsRepository = SettingsRepositoryImpl(
                pathPreferenceManger = prefs.pathPreferenceManger,
                appPreferenceManager = prefs.appPreferenceManager
            )
            val viewModel = WorkspaceViewModel(
                repository = workspaceRepository,
                pathPreferenceManger = prefs.pathPreferenceManger,
                settingsRepository = settingsRepository,
                analyticsManager = NoOpAnalyticsManager()
            )

            viewModel.handleIntent(WorkspaceIntent.OnAddPath(workspaceDir.absolutePath))
            TestEnvironment.waitUntil {
                viewModel.uiState.value.selectedPaths.contains(workspaceDir.absolutePath)
            }
            assertTrue(viewModel.uiState.value.selectedPaths.contains(workspaceDir.absolutePath))

            viewModel.handleIntent(WorkspaceIntent.OnAnalyzeWorkspace)
            TestEnvironment.waitUntil(timeoutMs = 30_000) {
                val state = viewModel.uiState.value
                !state.isAnalyzing && state.projects.isNotEmpty()
            }

            val state = viewModel.uiState.value
            assertFalse(state.isAnalyzing)
            assertNull(state.error)
            assertTrue(state.projects.any { it.projectName == "VmWorkspaceProject" })
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
