package com.meet.dev.analyzer.data.repository.project

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.data.repository.project.helpers.DependencyAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.PluginAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectFileScanner
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectOverviewAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.VersionCatalogParser
import com.meet.dev.analyzer.data.repository.storage.helpers.GradleAnalyzer
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProjectAnalyzerRepositoryImplTest {

    @Test
    fun `analyzeProject inspects real DevAnalyzer project path`() = runTest {
        val tempDir = TestEnvironment.createTempDir("project_repo_real_test")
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

            val realProjectRoot = TestEnvironment.resolveRealProjectRoot()
            val progressEvents = mutableListOf<Float>()

            val projectInfo = repository.analyzeProject(realProjectRoot.absolutePath) { progress, _ ->
                progressEvents.add(progress)
            }

            assertEquals("DevAnalyzer", projectInfo.projectOverviewInfo.projectName)
            assertEquals(realProjectRoot.absolutePath, projectInfo.projectOverviewInfo.projectPath)
            assertTrue(projectInfo.moduleBuildFileInfos.isNotEmpty(), "Expected composeApp module build file")
            assertNotNull(projectInfo.settingsGradleFileInfo, "Expected settings.gradle.kts")
            assertNotNull(projectInfo.versionCatalogFileInfo, "Expected libs.versions.toml")
            assertTrue(projectInfo.plugins.isNotEmpty(), "Expected parsed plugins")
            assertTrue(projectInfo.dependencies.isNotEmpty(), "Expected parsed dependencies")
            assertTrue(projectInfo.projectFiles.isNotEmpty(), "Expected project files")
            assertEquals(1f, progressEvents.lastOrNull())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `analyzeProject inspects real temp Gradle project with version catalog`() = runTest {
        val tempDir = TestEnvironment.createTempDir("project_repo_sample_test")
        try {
            val prefs = TestEnvironment.createPreferenceManagers(tempDir)
            val storagePaths = TestEnvironment.createSampleStorageLayout(tempDir)
            prefs.pathPreferenceManger.saveGradleUserHomePath(storagePaths.gradleHomePath)

            val sampleProject = TestEnvironment.createSampleGradleProject(tempDir, "SampleKmpApp")
            val repository = ProjectAnalyzerRepositoryImpl(
                fileScanner = ProjectFileScanner(),
                versionCatalogParser = VersionCatalogParser(),
                dependencyAnalyzer = DependencyAnalyzer(),
                pluginAnalyzer = PluginAnalyzer(),
                projectOverviewAnalyzer = ProjectOverviewAnalyzer(),
                gradleAnalyzer = GradleAnalyzer(prefs.pathPreferenceManger)
            )

            val info = repository.analyzeProject(sampleProject.absolutePath) { _, _ -> }

            assertEquals("SampleKmpApp", info.projectOverviewInfo.projectName)
            assertEquals("8.10.2", info.projectOverviewInfo.gradleVersion)
            assertTrue(info.moduleBuildFileInfos.any { File(it.path).name == "build.gradle.kts" })
            assertNotNull(info.gradleWrapperPropertiesFileInfo)
            assertNotNull(info.versionCatalog)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
