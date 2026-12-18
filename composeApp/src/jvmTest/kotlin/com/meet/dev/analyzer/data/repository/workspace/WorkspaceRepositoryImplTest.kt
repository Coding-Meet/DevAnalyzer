package com.meet.dev.analyzer.data.repository.workspace

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.data.repository.project.helpers.DependencyAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.PluginAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectFileScanner
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectOverviewAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.VersionCatalogParser
import com.meet.dev.analyzer.data.repository.storage.helpers.AndroidSdkAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.AvdAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.GradleAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.KonanAnalyzer
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WorkspaceRepositoryImplTest {

    @Test
    fun `analyzeWorkspace scans real workspace path and reports projects and resources`() = runTest {
        val tempDir = TestEnvironment.createTempDir("workspace_repo_test")
        try {
            val prefs = TestEnvironment.createPreferenceManagers(tempDir)
            val storagePaths = TestEnvironment.createSampleStorageLayout(tempDir)
            val workspaceRoot = File(tempDir, "workspace").apply { mkdirs() }
            TestEnvironment.createSampleGradleProject(workspaceRoot, "WorkspaceApp")

            prefs.pathPreferenceManger.saveSdkPath(storagePaths.sdkPath)
            prefs.pathPreferenceManger.saveGradleUserHomePath(storagePaths.gradleHomePath)
            prefs.pathPreferenceManger.saveKonanFolderPath(storagePaths.konanPath)
            prefs.pathPreferenceManger.saveAvdLocationPath(storagePaths.avdPath)

            val repository = WorkspaceRepositoryImpl(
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

            val realProjectParent = TestEnvironment.resolveRealProjectRoot().parentFile.absolutePath
            val progressList = mutableListOf<Float>()

            val result = repository.analyzeWorkspace(
                workspacePaths = listOf(workspaceRoot.absolutePath, realProjectParent),
                sdkPath = storagePaths.sdkPath,
                gradleHomePath = storagePaths.gradleHomePath,
                konanPath = storagePaths.konanPath,
                onProgress = { progress, _ -> progressList.add(progress) }
            )

            assertTrue(result.projects.any { it.projectName == "WorkspaceApp" })
            assertTrue(result.projects.any { it.projectName == "DevAnalyzer" })
            assertEquals(1f, progressList.lastOrNull())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
