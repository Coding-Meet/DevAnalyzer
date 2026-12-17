package com.meet.dev.analyzer.data.repository.workspace

import com.meet.dev.analyzer.data.models.project.Platform
import com.meet.dev.analyzer.data.models.project.ProjectOverviewInfo
import com.meet.dev.analyzer.data.models.workspace.ResourceCategory
import com.meet.dev.analyzer.data.models.workspace.UnusedResourceItem
import com.meet.dev.analyzer.data.models.workspace.WorkspaceAnalysisResult
import com.meet.dev.analyzer.data.repository.project.helpers.DependencyAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.PluginAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectFileScanner
import com.meet.dev.analyzer.data.repository.project.helpers.ProjectOverviewAnalyzer
import com.meet.dev.analyzer.data.repository.project.helpers.VersionCatalogParser
import com.meet.dev.analyzer.data.repository.storage.helpers.AndroidSdkAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.AvdAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.GradleAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.KonanAnalyzer
import com.meet.dev.analyzer.utility.crash_report.AppLogger
import com.meet.dev.analyzer.utility.crash_report.AppLogger.tagName
import com.meet.dev.analyzer.utility.platform.FolderFileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class WorkspaceRepositoryImpl(
    private val projectFileScanner: ProjectFileScanner,
    private val versionCatalogParser: VersionCatalogParser,
    private val projectOverviewAnalyzer: ProjectOverviewAnalyzer,
    private val androidSdkAnalyzer: AndroidSdkAnalyzer,
    private val gradleAnalyzer: GradleAnalyzer,
    private val konanAnalyzer: KonanAnalyzer,
    private val avdAnalyzer: AvdAnalyzer,
    private val dependencyAnalyzer: DependencyAnalyzer,
    private val pluginAnalyzer: PluginAnalyzer
) : WorkspaceRepository {

    private val TAG = tagName(javaClass)

    override suspend fun analyzeWorkspace(
        workspacePaths: List<String>,
        sdkPath: String,
        gradleHomePath: String,
        konanPath: String,
        onProgress: (progress: Float, status: String) -> Unit
    ): WorkspaceAnalysisResult = withContext(Dispatchers.IO) {
        AppLogger.i(TAG) { "Starting workspace analysis.\nWorkspaces: $workspacePaths\nSDK: $sdkPath\nGradle: $gradleHomePath\nKonan: $konanPath" }

        try {
            coroutineScope {
                // Start system resource analyzers concurrently while scanning projects
                val sdkInfoDeferred = async { androidSdkAnalyzer.analyzeAndroidSdkData() }
                val gradleInfoDeferred = async { gradleAnalyzer.analyzeGradleData() }
                val konanInfoDeferred = async { konanAnalyzer.analyzeKonanData() }
                val avdInfoDeferred = async { avdAnalyzer.analyzeAvdData() }

                // 1. Scan Projects across all workspace directories in parallel
                onProgress(0.1f, "Scanning project folders...")
                val projectDirs = workspacePaths
                    .map { File(it) }
                    .filter { it.exists() && it.isDirectory }
                    .map { workspaceDir -> async { projectFileScanner.findGradleProjects(workspaceDir) } }
                    .awaitAll()
                    .flatten()
                    .distinctBy { it.canonicalPath }

                val totalProjects = projectDirs.size.coerceAtLeast(1)
                val completedCount = AtomicInteger(0)

                val projects = projectDirs.map { projectDir ->
                    async {
                        val moduleBuildFilesDeferred = async { projectFileScanner.findModuleBuildFiles(projectDir) }
                        val settingsGradleDeferred = async { projectFileScanner.findSettingsGradleFiles(projectDir) }
                        val gradleWrapperDeferred = async { projectFileScanner.findGradleWrapperProFile(projectDir) }
                        val versionCatalogFileDeferred = async { projectFileScanner.findVersionCatalogFile(projectDir) }

                        val moduleBuildFileInfos = moduleBuildFilesDeferred.await()
                        val settingsGradleFileInfo = settingsGradleDeferred.await()
                        val gradleWrapperPropertiesFileInfo = gradleWrapperDeferred.await()
                        val versionCatalogFileInfo = versionCatalogFileDeferred.await()

                        val versionCatalog = versionCatalogParser.findVersionCatalog(versionCatalogFileInfo)

                        val overview = projectOverviewAnalyzer.findProjectOverviewInfo(
                            projectDir = projectDir,
                            settingsGradleFileInfo = settingsGradleFileInfo,
                            gradleWrapperPropertiesFileInfo = gradleWrapperPropertiesFileInfo,
                            versionCatalog = versionCatalog,
                            moduleBuildFileInfos = moduleBuildFileInfos
                        )

                        val done = completedCount.incrementAndGet()
                        val progressVal = 0.1f + (0.5f * (done.toFloat() / totalProjects))
                        onProgress(progressVal, "Analyzing project: ${projectDir.name}")
                        overview
                    }
                }.awaitAll()

                val usedCompileSdks = mutableSetOf<String>()
                val usedMinSdks = mutableSetOf<String>()
                val usedTargetSdks = mutableSetOf<String>()
                val usedBuildTools = mutableSetOf<String>()
                val usedGradleVersions = mutableSetOf<String>()
                val usedKotlinVersions = mutableSetOf<String>()
                val usedNdkVersions = mutableSetOf<String>()
                val usedCmakeVersions = mutableSetOf<String>()
                val usedJdkVersions = mutableSetOf<String>()

                projects.forEach { overview ->
                    overview.compileSdkVersion?.let { usedCompileSdks.add(it) }
                    overview.minSdkVersion?.let { usedMinSdks.add(it) }
                    overview.targetSdkVersion?.let { usedTargetSdks.add(it) }
                    overview.buildToolsSdk?.let { usedBuildTools.add(it) }
                    overview.gradleVersion?.let { usedGradleVersions.add(it) }
                    overview.kotlinVersion?.let { usedKotlinVersions.add(it) }
                    overview.ndkVersion?.let { usedNdkVersions.add(it) }
                    overview.cmakeVersion?.let { usedCmakeVersions.add(it) }
                    overview.jdkVersion?.let { usedJdkVersions.add(it) }
                }

                AppLogger.i(TAG) {
                    "Active project stats:\n" +
                            "Compile SDKs: $usedCompileSdks\n" +
                            "Build Tools: $usedBuildTools\n" +
                            "Gradle: $usedGradleVersions\n" +
                            "Kotlin: $usedKotlinVersions\n" +
                            "NDK: $usedNdkVersions\n" +
                            "CMake: $usedCmakeVersions\n" +
                            "JDK: $usedJdkVersions"
                }

                // 2. Scan Local System Resources
                val unusedResources = mutableListOf<UnusedResourceItem>()
                val activeResources = mutableListOf<UnusedResourceItem>()

                // 2.a Android SDK Platforms
                onProgress(0.6f, "Scanning installed Android SDK Platforms...")
                val sdkInfo = sdkInfoDeferred.await()
            val apiRegex = Regex("""android-(\d+)""")
            sdkInfo.platformInfo.platforms.forEach { item ->
                val apiVal = apiRegex.find(item.name)?.groupValues?.get(1)
                    ?: item.name.substringAfter("android-")
                val isUsed =
                    usedCompileSdks.contains(apiVal) || usedCompileSdks.any { it.contains(apiVal) } ||
                            usedTargetSdks.contains(apiVal) || usedTargetSdks.any {
                        it.contains(
                            apiVal
                        )
                    } ||
                            usedMinSdks.contains(apiVal) || usedMinSdks.any { it.contains(apiVal) }
                val usingProjects = if (isUsed) {
                    projects.filter {
                        it.compileSdkVersion == apiVal || it.compileSdkVersion?.contains(apiVal) == true ||
                                it.targetSdkVersion == apiVal || it.targetSdkVersion?.contains(
                            apiVal
                        ) == true ||
                                it.minSdkVersion == apiVal || it.minSdkVersion?.contains(apiVal) == true
                    }.map { it.projectName }
                } else emptyList()
                val resource = UnusedResourceItem(
                    name = "Android Platform API $apiVal",
                    version = apiVal,
                    category = ResourceCategory.ANDROID_SDK_PLATFORM,
                    path = item.path,
                    sizeBytes = item.sizeBytes,
                    sizeFormatted = item.sizeReadable,
                    usedByProjects = usingProjects
                )
                if (isUsed) activeResources.add(resource) else unusedResources.add(resource)
            }

            // 2.b Android SDK Build Tools
            onProgress(0.7f, "Scanning installed Android SDK Build Tools...")
            sdkInfo.buildToolInfo.buildTools.forEach { item ->
                val buildToolsVersion = item.name
                val isUsed =
                    usedBuildTools.contains(buildToolsVersion) || usedCompileSdks.any { sdk ->
                        buildToolsVersion.startsWith("$sdk.")
                    }
                val usingProjects = if (isUsed) {
                    projects.filter {
                        it.buildToolsSdk == buildToolsVersion ||
                                it.compileSdkVersion?.let { sdk -> buildToolsVersion.startsWith("$sdk.") } == true
                    }.map { it.projectName }
                } else emptyList()
                val resource = UnusedResourceItem(
                    name = "Build Tools $buildToolsVersion",
                    version = buildToolsVersion,
                    category = ResourceCategory.ANDROID_BUILD_TOOLS,
                    path = item.path,
                    sizeBytes = item.sizeBytes,
                    sizeFormatted = item.sizeReadable,
                    usedByProjects = usingProjects
                )
                if (isUsed) activeResources.add(resource) else unusedResources.add(resource)
            }

            // 2.c Gradle Wrappers & Version-specific Caches
            onProgress(0.8f, "Scanning Gradle wrapper cache...")
            val gradleInfo = gradleInfoDeferred.await()
            gradleInfo.wrapperInfo.wrapperItems.forEach { item ->
                val version = item.version
                val isUsed = usedGradleVersions.contains(version)
                val usingProjects = if (isUsed) {
                    projects.filter { it.gradleVersion == version }.map { it.projectName }
                } else emptyList()
                val resource = UnusedResourceItem(
                    name = "Gradle Wrapper $version",
                    version = version,
                    category = ResourceCategory.GRADLE_WRAPPER,
                    path = item.path,
                    sizeBytes = item.sizeBytes,
                    sizeFormatted = item.sizeReadable,
                    usedByProjects = usingProjects
                )
                if (isUsed) activeResources.add(resource) else unusedResources.add(resource)

                // Check for matching version cache folder
                val cacheItem =
                    gradleInfo.cachesGradleWrapperInfo.cachesGradleWrapperItems.find { it.version == version }
                if (cacheItem != null) {
                    val cacheResource = UnusedResourceItem(
                        name = "Gradle Cache $version",
                        version = version,
                        category = ResourceCategory.GRADLE_WRAPPER,
                        path = cacheItem.path,
                        sizeBytes = cacheItem.sizeBytes,
                        sizeFormatted = cacheItem.sizeReadable,
                        usedByProjects = usingProjects
                    )
                    if (isUsed) activeResources.add(cacheResource) else unusedResources.add(
                        cacheResource
                    )
                }
            }

            // 2.d Gradle Dependency Library Cache (modules-2)
            onProgress(0.85f, "Scanning Gradle global dependency cache...")
            val gradleDependencyCacheDir = File(gradleHomePath, "caches/modules-2")
            if (gradleDependencyCacheDir.exists() && gradleDependencyCacheDir.isDirectory) {
                val size = FolderFileUtils.calculateFolderSize(gradleDependencyCacheDir, false)
                if (size > 0) {
                    // Global caches are cleanable on request, show as unused
                    unusedResources.add(
                        UnusedResourceItem(
                            name = "Gradle Library Dependency Cache",
                            version = "Global",
                            category = ResourceCategory.GRADLE_DEPENDENCY_CACHE,
                            path = gradleDependencyCacheDir.absolutePath,
                            sizeBytes = size,
                            sizeFormatted = FolderFileUtils.formatSize(size)
                        )
                    )
                }
            }

            // 2.e Kotlin Native Compilers
            onProgress(0.9f, "Scanning Kotlin Native cache...")
            val konanInfo = konanInfoDeferred.await()
            konanInfo.kotlinNativeInfo.kotlinNativeItems.forEach { item ->
                val version = item.version ?: "Unknown"
                val usingProjects = projects
                    .filter { projectOverviewInfo ->
                        projectOverviewInfo.kotlinVersion == version &&
                                projectOverviewInfo.platformList.any {
                                    it == Platform.iOS
                                }
                    }
                    .map { it.projectName }

                val isUsed = usingProjects.isNotEmpty()

                val resource = UnusedResourceItem(
                    name = "Kotlin Native Compiler $version",
                    version = version,
                    category = ResourceCategory.KOTLIN_NATIVE,
                    path = item.path,
                    sizeBytes = item.sizeBytes,
                    sizeFormatted = item.sizeReadable,
                    usedByProjects = usingProjects
                )

                if (isUsed) {
                    activeResources.add(resource)
                } else {
                    unusedResources.add(resource)
                }
            }
            // 2.f Android SDK NDK Versions
            onProgress(0.92f, "Scanning Android SDK NDK versions...")
            sdkInfo.ndkInfo.ndkItems.forEach { item ->
                val version = item.name
                val isUsed = usedNdkVersions.contains(version)
                val usingProjects = if (isUsed) {
                    projects.filter { it.ndkVersion == version }.map { it.projectName }
                } else emptyList()
                val resource = UnusedResourceItem(
                    name = "Android NDK $version",
                    version = version,
                    category = ResourceCategory.ANDROID_NDK,
                    path = item.path,
                    sizeBytes = item.sizeBytes,
                    sizeFormatted = item.sizeReadable,
                    usedByProjects = usingProjects
                )
                if (isUsed) activeResources.add(resource) else unusedResources.add(resource)
            }

            // 2.g Android SDK CMake Versions
            onProgress(0.94f, "Scanning Android SDK CMake versions...")
            sdkInfo.cmakeInfo.cmakeItems.forEach { item ->
                val version = item.name
                val isUsed = usedCmakeVersions.contains(version)
                val usingProjects = if (isUsed) {
                    projects.filter { it.cmakeVersion == version }.map { it.projectName }
                } else emptyList()
                val resource = UnusedResourceItem(
                    name = "Android CMake $version",
                    version = version,
                    category = ResourceCategory.ANDROID_CMAKE,
                    path = item.path,
                    sizeBytes = item.sizeBytes,
                    sizeFormatted = item.sizeReadable,
                    usedByProjects = usingProjects
                )
                if (isUsed) activeResources.add(resource) else unusedResources.add(resource)
            }

            // 2.h Android SDK Sources
            onProgress(0.96f, "Scanning Android SDK Sources...")
            sdkInfo.sourcesInfo.sources.forEach { item ->
                val version = item.name
                val isUsed =
                    usedCompileSdks.contains(version) || usedCompileSdks.any { it.contains(version) }
                val usingProjects = if (isUsed) {
                    projects.filter {
                        it.compileSdkVersion == version || it.compileSdkVersion?.contains(
                            version
                        ) == true
                    }.map { it.projectName }
                } else emptyList()
                val resource = UnusedResourceItem(
                    name = "Android SDK Sources $version",
                    version = version,
                    category = ResourceCategory.ANDROID_SDK_SOURCES,
                    path = item.path,
                    sizeBytes = item.sizeBytes,
                    sizeFormatted = item.sizeReadable,
                    usedByProjects = usingProjects
                )
                if (isUsed) activeResources.add(resource) else unusedResources.add(resource)
            }

            // 2.i Android Virtual Devices
            onProgress(0.97f, "Scanning Android Virtual Devices...")
            val avdInfo = avdInfoDeferred.await()
            avdInfo.avdItemList.forEach { item ->
                unusedResources.add(
                    UnusedResourceItem(
                        name = item.name,
                        version = item.apiLevel ?: "Unknown",
                        category = ResourceCategory.ANDROID_AVD,
                        path = item.path,
                        sizeBytes = item.sizeBytes,
                        sizeFormatted = item.actualStorage,
                        usedByProjects = emptyList()
                    )
                )
            }

            // 2.j Android System Images
            onProgress(0.98f, "Scanning Android System Images...")
            sdkInfo.systemImageInfo.systemImages.forEach { item ->
                val apiVal = apiRegex.find(item.name)?.groupValues?.get(1)
                    ?: item.name.substringAfter("android-")

                val usedByAnyAvd = avdInfo.avdItemList.any { avd ->
                    avd.apiLevel == apiVal || avd.apiLevel == "android-$apiVal"
                }

                val resource = UnusedResourceItem(
                    name = "System Image ${item.name}",
                    version = apiVal,
                    category = ResourceCategory.ANDROID_SYSTEM_IMAGE,
                    path = item.path,
                    sizeBytes = item.sizeBytes,
                    sizeFormatted = item.sizeReadable,
                    usedByProjects = emptyList()
                )
                if (usedByAnyAvd) activeResources.add(resource) else unusedResources.add(resource)
            }

            // 2.k Gradle Daemons
            onProgress(0.86f, "Scanning Gradle daemons...")
            gradleInfo.daemonInfo.daemonItems.forEach { item ->
                unusedResources.add(
                    UnusedResourceItem(
                        name = "Gradle Daemon Logs ${item.name}",
                        version = item.name,
                        category = ResourceCategory.GRADLE_DAEMON,
                        path = item.path,
                        sizeBytes = item.sizeBytes,
                        sizeFormatted = item.sizeReadable
                    )
                )
            }

            // 2.l Gradle Toolchain JDKs
            onProgress(0.87f, "Scanning Gradle JDKs...")
            gradleInfo.jdkInfo.jdkItems.forEach { item ->
                val version = item.name

                val usingProjects = projects
                    .filter { project ->
                        project.jdkVersion != null &&
                                (version.contains(project.jdkVersion) ||
                                                project.jdkVersion.contains(version)
                                        )
                    }
                    .map { it.projectName }

                val isUsed = usingProjects.isNotEmpty()

                val resource = UnusedResourceItem(
                    name = "Gradle Toolchain JDK $version",
                    version = version,
                    category = ResourceCategory.GRADLE_JDK,
                    path = item.path,
                    sizeBytes = item.sizeBytes,
                    sizeFormatted = item.sizeReadable,
                    usedByProjects = usingProjects
                )

                if (isUsed) {
                    activeResources.add(resource)
                } else {
                    unusedResources.add(resource)
                }
            }

            // 2.m Other Gradle Caches & Temp Files
            onProgress(0.88f, "Scanning other Gradle caches...")
            gradleInfo.otherGradleFolderInfo.otherGradleFolderItems.forEach { item ->
                val category = when (item.version) {
                    ".tmp" -> ResourceCategory.GRADLE_TEMP_FILES
                    "build-cache-1" -> ResourceCategory.GRADLE_BUILD_CACHE
                    "transforms-3", "jars-9" -> ResourceCategory.GRADLE_TRANSFORMS_CACHE
                    else -> null
                }
                if (category != null) {
                    unusedResources.add(
                        UnusedResourceItem(
                            name = when (item.version) {
                                ".tmp" -> "Gradle Temporary Files"
                                "build-cache-1" -> "Gradle Local Build Cache"
                                "transforms-3" -> "Gradle Dependency Transforms Cache"
                                "jars-9" -> "Gradle Cached Jars"
                                else -> item.version
                            },
                            version = "Global",
                            category = category,
                            path = item.path,
                            sizeBytes = item.sizeBytes,
                            sizeFormatted = item.sizeReadable
                        )
                    )
                }
            }

//            val aggregatedDeps = rawDepsList.groupBy { it.second.id }.map { (depId, pairs) ->
//                val first = pairs.first().second
//                val group = first.group
//                val name = first.name
//                val versionsMap = pairs.groupBy { it.second.version ?: "unspecified" }
//                    .mapValues { entry -> entry.value.map { it.first }.distinct().sorted() }
//                WorkspaceDependencyInfo(
//                    id = depId,
//                    group = group,
//                    artifact = name,
//                    versionsInUse = versionsMap
//                )
//            }.sortedBy { it.id.lowercase() }
//
//            val aggregatedPlugins = rawPluginsList.groupBy { it.second.id }.map { (pluginId, pairs) ->
//                val versionsMap = pairs.groupBy { it.second.version ?: "unspecified" }
//                    .mapValues { entry -> entry.value.map { it.first }.distinct().sorted() }
//                WorkspacePluginInfo(
//                    id = pluginId,
//                    versionsInUse = versionsMap
//                )
//            }.sortedBy { it.id.lowercase() }

            onProgress(1f, "Analysis Complete")
                WorkspaceAnalysisResult(
                    projects = projects,
                    unusedResources = unusedResources.sortedByDescending { it.sizeBytes },
                    activeResources = activeResources.sortedByDescending { it.sizeBytes },
                )
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, e) { "Error analyzing workspace" }
            WorkspaceAnalysisResult(emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        }
    }

    override suspend fun deleteResource(path: String): Pair<Boolean, String?> =
        withContext(Dispatchers.IO) {
            return@withContext try {
                val file = File(path)
                if (!file.exists()) {
                    Pair(false, "Path does not exist: $path")
                } else {
                    val success = file.deleteRecursively()
                    if (success) {
                        if (file.name.endsWith(".avd", ignoreCase = true)) {
                            val parent = file.parentFile
                            val iniFile = File(parent, file.nameWithoutExtension + ".ini")
                            if (iniFile.exists()) {
                                iniFile.delete()
                            }
                        }
                        Pair(true, null)
                    } else {
                        Pair(
                            false,
                            "Failed to delete files recursively. Check permissions or file usage lock."
                        )
                    }
                }
            } catch (e: Exception) {
                AppLogger.e(TAG, e) { "Exception deleting path: $path" }
                Pair(false, e.message)
            }
        }
}
