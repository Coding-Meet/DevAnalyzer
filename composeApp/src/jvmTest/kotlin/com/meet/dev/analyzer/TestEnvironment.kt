package com.meet.dev.analyzer

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.meet.dev.analyzer.data.datastore.AppPreferenceManager
import com.meet.dev.analyzer.data.datastore.PathPreferenceManger
import com.meet.dev.analyzer.utility.platform.AppEnvironment
import com.meet.dev.analyzer.utility.platform.DesktopConfig
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files

object TestEnvironment {

    fun createTempDir(prefix: String): File {
        return Files.createTempDirectory(prefix).toFile().apply {
            deleteOnExit()
        }
    }

    fun resolveRealProjectRoot(): File {
        val cwd = File(".").canonicalFile
        return when {
            File(cwd, "settings.gradle.kts").exists() -> cwd
            cwd.parentFile != null && File(cwd.parentFile, "settings.gradle.kts").exists() -> cwd.parentFile
            else -> error("Could not locate DevAnalyzer root from ${cwd.absolutePath}")
        }
    }

    fun createTestDataStore(tempDir: File, name: String = "test_prefs.preferences_pb"): Pair<DataStore<Preferences>, CoroutineScope> {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val prefsFile = File(tempDir, name)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { prefsFile }
        )
        return dataStore to scope
    }

    fun createPreferenceManagers(tempDir: File): TestPreferences {
        val (dataStore, scope) = createTestDataStore(tempDir)
        return TestPreferences(
            dataStore = dataStore,
            scope = scope,
            appPreferenceManager = AppPreferenceManager(dataStore),
            pathPreferenceManger = PathPreferenceManger(dataStore)
        )
    }

    fun createDesktopConfig(
        version: String = "1.3.0",
        updaterUrl: String = "http://127.0.0.1:0/releases/latest",
        feedbackUrl: String = "http://127.0.0.1:0/feedback"
    ): DesktopConfig {
        return DesktopConfig(
            sentryDns = null,
            version = version,
            enableAnalytics = false,
            enableSentry = false,
            appEnvironment = AppEnvironment.Debug,
            updaterUrl = updaterUrl,
            feedbackUrl = feedbackUrl
        )
    }

    fun createSampleGradleProject(rootDir: File, projectName: String = "SampleApp"): File {
        val projectDir = File(rootDir, projectName).apply { mkdirs() }
        File(projectDir, "settings.gradle.kts").writeText(
            """
            rootProject.name = "$projectName"
            include(":app")
            """.trimIndent()
        )
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins {
                alias(libs.plugins.kotlinJvm) apply false
            }
            """.trimIndent()
        )
        val wrapperDir = File(projectDir, "gradle/wrapper").apply { mkdirs() }
        File(wrapperDir, "gradle-wrapper.properties").writeText(
            """
            distributionUrl=https\://services.gradle.org/distributions/gradle-8.10.2-bin.zip
            """.trimIndent()
        )
        val gradleDir = File(projectDir, "gradle").apply { mkdirs() }
        File(gradleDir, "libs.versions.toml").writeText(
            """
            [versions]
            kotlin = "2.1.0"
            coroutines = "1.9.0"
            compileSdk = "35"
            minSdk = "24"
            targetSdk = "35"

            [libraries]
            kotlinx-coroutines-core = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-core", version.ref = "coroutines" }

            [plugins]
            kotlinJvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
            """.trimIndent()
        )

        val appDir = File(projectDir, "app").apply { mkdirs() }
        File(appDir, "build.gradle.kts").writeText(
            """
            plugins {
                alias(libs.plugins.kotlinJvm)
            }
            dependencies {
                implementation(libs.kotlinx.coroutines.core)
            }
            """.trimIndent()
        )
        val appBuildDir = File(appDir, "build/outputs").apply { mkdirs() }
        File(appBuildDir, "sample.txt").writeText("build output artifact data")

        val rootBuildDir = File(projectDir, "build/tmp").apply { mkdirs() }
        File(rootBuildDir, "root.bin").writeText("root build temp")

        return projectDir
    }

    fun createSampleStorageLayout(baseDir: File): SampleStoragePaths {
        val sdkDir = File(baseDir, "android-sdk").apply { mkdirs() }
        val platform35 = File(sdkDir, "platforms/android-35").apply { mkdirs() }
        File(platform35, "android.jar").writeText("android-35-jar")
        val buildTools = File(sdkDir, "build-tools/35.0.0").apply { mkdirs() }
        File(buildTools, "aapt2").writeText("aapt2-binary")
        val ndkDir = File(sdkDir, "ndk/27.0.12077973").apply { mkdirs() }
        File(ndkDir, "source.properties").writeText("Pkg.Revision = 27.0.12077973")

        val gradleHome = File(baseDir, "gradle-home").apply { mkdirs() }
        val wrapperDist = File(gradleHome, "wrapper/dists/gradle-8.10.2-bin/abc").apply { mkdirs() }
        File(wrapperDist, "gradle-8.10.2-bin.zip").writeText("gradle-dist")
        val cacheFiles = File(gradleHome, "caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.1.0/hash").apply { mkdirs() }
        File(cacheFiles, "kotlin-stdlib-2.1.0.jar").writeText("stdlib")

        val konanDir = File(baseDir, "konan").apply { mkdirs() }
        val knPrebuilt = File(konanDir, "kotlin-native-prebuilt-macos-aarch64-2.1.0").apply { mkdirs() }
        File(knPrebuilt, "konanc").writeText("konanc")
        val knDep = File(konanDir, "dependencies/llvm-19-aarch64-macos-essentials-79").apply { mkdirs() }
        File(knDep, "lib.a").writeText("llvm")

        val avdDir = File(baseDir, "avd").apply { mkdirs() }
        File(avdDir, "Pixel_8.ini").writeText("path=${File(avdDir, "Pixel_8.avd").absolutePath}\ntarget=android-35")
        val avdContent = File(avdDir, "Pixel_8.avd").apply { mkdirs() }
        File(avdContent, "config.ini").writeText("hw.device.name=pixel_8\ndisk.dataPartition.size=6G")
        File(avdContent, "userdata.img").writeText("userdata")

        val ideDir = File(baseDir, "ide-google").apply { mkdirs() }
        val studioDir = File(ideDir, "AndroidStudio2024.2").apply { mkdirs() }
        File(studioDir, "cache.bin").writeText("studio-cache")

        val jdkDir = File(baseDir, "jdk-21").apply { mkdirs() }
        File(jdkDir, "release").writeText("JAVA_VERSION=\"21.0.5\"")

        return SampleStoragePaths(
            sdkPath = sdkDir.absolutePath,
            gradleHomePath = gradleHome.absolutePath,
            konanPath = konanDir.absolutePath,
            avdPath = avdDir.absolutePath,
            androidFolderPath = File(baseDir, "android-folder").apply { mkdirs() }.absolutePath,
            ideGooglePath = ideDir.absolutePath,
            jdkPath = jdkDir.absolutePath
        )
    }

    fun startLocalHttpServer(handler: (HttpExchange) -> Unit): HttpServer {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            handler(exchange)
        }
        server.start()
        return server
    }

    fun waitUntil(timeoutMs: Long = 15_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition() && System.currentTimeMillis() < deadline) {
            Thread.sleep(25)
        }
    }
}

data class TestPreferences(
    val dataStore: DataStore<Preferences>,
    val scope: CoroutineScope,
    val appPreferenceManager: AppPreferenceManager,
    val pathPreferenceManger: PathPreferenceManger
)

data class SampleStoragePaths(
    val sdkPath: String,
    val gradleHomePath: String,
    val konanPath: String,
    val avdPath: String,
    val androidFolderPath: String,
    val ideGooglePath: String,
    val jdkPath: String
)
