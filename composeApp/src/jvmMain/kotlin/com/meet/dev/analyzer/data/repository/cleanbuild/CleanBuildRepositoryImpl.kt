package com.meet.dev.analyzer.data.repository.cleanbuild

import com.meet.dev.analyzer.data.models.cleanbuild.ModuleBuild
import com.meet.dev.analyzer.data.models.cleanbuild.ProjectBuildInfo
import com.meet.dev.analyzer.data.models.project.BuildFileType
import com.meet.dev.analyzer.utility.crash_report.AppLogger
import com.meet.dev.analyzer.utility.crash_report.AppLogger.tagName
import com.meet.dev.analyzer.utility.platform.FolderFileUtils.calculateFolderSize
import com.meet.dev.analyzer.utility.platform.FolderFileUtils.formatSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File

class CleanBuildRepositoryImpl : CleanBuildRepository {

    private val TAG = tagName(javaClass = javaClass)

    override suspend fun scanProjects(
        rootPath: String,
        updateProgress: (progress: Float, status: String) -> Unit
    ): List<ProjectBuildInfo> = withContext(Dispatchers.IO) {

        AppLogger.i(TAG) { "Scanning projects..." }

        try {
            val rootDir = File(rootPath)
            val projectDirs = rootDir.listFiles()?.filter { it.isDirectory }.orEmpty()
            val totalProjects = projectDirs.size.coerceAtLeast(1)

            val projects = mutableListOf<ProjectBuildInfo>()
            var scannedCount = 0

            projectDirs.forEach { projectDir ->

                updateProgress(
                    scannedCount.toFloat() / totalProjects,
                    "Scanning ${projectDir.name}"
                )

                // Detect Gradle project
                val isGradleProject = BuildFileType.entries.any {
                    File(projectDir, it.fileName).exists()
                }
                if (!isGradleProject) {
                    scannedCount++
                    return@forEach
                }

                // Find all build folders using recursive search
                val buildFolders = findBuildFolders(projectDir)

                val modules = coroutineScope {
                    buildFolders.map { buildDir ->
                        async {
                            val moduleDir = buildDir.parentFile
                            val isRootBuild = moduleDir == projectDir
                            val relativePath = moduleDir.relativeTo(projectDir).path
                            val moduleName = if (isRootBuild) {
                                projectDir.name
                            } else {
                                relativePath.replace(File.separatorChar, ':')
                            }

                            val size = calculateFolderSize(buildDir, false)
                            ModuleBuild(
                                moduleName = moduleName,
                                projectName = if (isRootBuild) null else projectDir.name,
                                path = buildDir.absolutePath,
                                sizeBytes = size,
                                sizeFormatted = formatSize(size)
                            )
                        }
                    }.awaitAll()
                }

                if (modules.isNotEmpty()) {
                    val totalSize = modules.sumOf { it.sizeBytes }
                    projects.add(
                        ProjectBuildInfo(
                            projectName = projectDir.name,
                            projectPath = projectDir.absolutePath,
                            modules = modules.sortedByDescending { it.sizeBytes },
                            sizeBytes = totalSize,
                            sizeFormatted = formatSize(totalSize)
                        )
                    )
                }

                scannedCount++
            }

            updateProgress(1f, "Scan completed")
            projects.sortedByDescending { it.sizeBytes }

        } catch (e: Exception) {
            AppLogger.e(TAG, e) { "Error scanning projects" }
            emptyList()
        }
    }

    private fun findBuildFolders(projectDir: File): List<File> {
        val buildFolders = mutableListOf<File>()
        val skippedDirs = setOf("src", "gradle", "node_modules", "iosApp")

        projectDir.walkTopDown()
            .maxDepth(4)
            .onEnter { dir ->
                when {
                    dir.name == "build" -> {
                        buildFolders.add(dir)
                        false
                    }
                    dir != projectDir && (dir.name.startsWith(".") || dir.name in skippedDirs) -> false
                    else -> true
                }
            }
            .forEach { _ -> }

        return buildFolders
    }

    override suspend fun deleteBuildFolder(path: String): Pair<Boolean, String?> {
        return try {
            val file = File(path)

            if (!file.exists()) {
                AppLogger.e(TAG) { "Path does not exist: $path" }
                return Pair(false, "Path does not exist")
            }

            val success = file.deleteRecursively()

            if (success) {
                Pair(true, null)
            } else {
                AppLogger.e(TAG) { "Failed to delete folder: $path" }
                Pair(false, "Failed to delete folder (possibly in use or permission denied)")
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, e) { "Error deleting folder: $path" }
            Pair(false, e.message)
        }
    }

}
