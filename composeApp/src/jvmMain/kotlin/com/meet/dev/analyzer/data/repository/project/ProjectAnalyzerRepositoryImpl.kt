package com.meet.dev.analyzer.data.repository.project

import com.meet.dev.analyzer.data.models.project.ProjectInfo
import com.meet.dev.analyzer.data.repository.project.helpers.DependencyAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.PluginAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectFileScanner
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectOverviewAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.VersionCatalogParser
import com.meet.dev.analyzer.data.repository.storage.helpers.GradleAnalyzer
import com.meet.dev.analyzer.utility.crash_report.AppLogger
import com.meet.dev.analyzer.utility.crash_report.AppLogger.tagName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File

class ProjectAnalyzerRepositoryImpl(
    private val fileScanner: ProjectFileScanner,
    private val versionCatalogParser: VersionCatalogParser,
    private val dependencyAnalyzer: DependencyAnalyzer,
    private val pluginAnalyzer: PluginAnalyzer,
    private val projectOverviewAnalyzer: ProjectOverviewAnalyzer,
    private val gradleAnalyzer: GradleAnalyzer
) : ProjectAnalyzerRepository {

    private val TAG = tagName(javaClass = javaClass)

    override suspend fun analyzeProject(
        projectPath: String, updateProgress: (progress: Float, status: String) -> Unit
    ): ProjectInfo = withContext(Dispatchers.IO) {
        AppLogger.i(tag = TAG) { "Starting project analysis for: $projectPath" }

        val projectDir = File(projectPath)

        updateProgress(0.1f, "Finding build files...")

        coroutineScope {
            val moduleBuildFilesDeferred = async { fileScanner.findModuleBuildFiles(projectDir = projectDir) }
            val settingsGradleDeferred = async { fileScanner.findSettingsGradleFiles(projectDir = projectDir) }
            val propertiesDeferred = async { fileScanner.findPropertiesFiles(projectDir = projectDir) }
            val gradleWrapperDeferred = async { fileScanner.findGradleWrapperProFile(projectDir = projectDir) }
            val versionCatalogFileDeferred = async { fileScanner.findVersionCatalogFile(projectDir = projectDir) }
            val gradleModulesDeferred = async { gradleAnalyzer.getGradleModulesInfo() }
            val projectFilesDeferred = async { fileScanner.findProjectFiles(projectDir) }

            val moduleBuildFileInfos = moduleBuildFilesDeferred.await()
            val settingsGradleFileInfo = settingsGradleDeferred.await()
            val propertiesFileInfo = propertiesDeferred.await()
            val gradleWrapperPropertiesFileInfo = gradleWrapperDeferred.await()
            val versionCatalogFileInfo = versionCatalogFileDeferred.await()

            updateProgress(0.3f, "Analyzing modules...")
            val versionCatalog =
                versionCatalogParser.findVersionCatalog(versionCatalogFileInfo = versionCatalogFileInfo)

            val projectOverviewInfo =
                projectOverviewAnalyzer.findProjectOverviewInfo(
                    projectDir = projectDir,
                    settingsGradleFileInfo = settingsGradleFileInfo,
                    gradleWrapperPropertiesFileInfo = gradleWrapperPropertiesFileInfo,
                    versionCatalog = versionCatalog,
                    moduleBuildFileInfos = moduleBuildFileInfos
                )

            updateProgress(0.5f, "Analyzing plugins and dependencies...")
            val gradleModulesInfo = gradleModulesDeferred.await()
            val pluginsDeferred = async {
                pluginAnalyzer.findPlugin(
                    moduleBuildFileInfos = moduleBuildFileInfos,
                    versionCatalog = versionCatalog,
                    gradleModulesInfo = gradleModulesInfo,
                )
            }
            val dependenciesDeferred = async {
                dependencyAnalyzer.findDependencies(
                    moduleBuildFileInfos = moduleBuildFileInfos,
                    versionCatalog = versionCatalog,
                    gradleModulesInfo = gradleModulesInfo
                )
            }
            val plugins = pluginsDeferred.await()
            val dependencies = dependenciesDeferred.await()

            updateProgress(0.7f, "Building project info...")
            val modulesWithDependency =
                dependencyAnalyzer.addDependencyEachModule(
                    moduleBuildFileInfos = moduleBuildFileInfos,
                    plugins = plugins,
                    dependencies = dependencies
                )

            val projectFiles = projectFilesDeferred.await()

            val projectInfo = ProjectInfo(
                projectOverviewInfo = projectOverviewInfo,
                plugins = plugins,
                dependencies = dependencies,
                moduleBuildFileInfos = modulesWithDependency,
                settingsGradleFileInfo = settingsGradleFileInfo,
                propertiesFileInfo = propertiesFileInfo,
                gradleWrapperPropertiesFileInfo = gradleWrapperPropertiesFileInfo,
                versionCatalogFileInfo = versionCatalogFileInfo,
                versionCatalog = versionCatalog,
                projectFiles = projectFiles,
            )
            updateProgress(1f, "Analysis complete")
            projectInfo
        }
    }
}
