package com.meet.dev.analyzer.data.repository.storage

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.data.repository.storage.helpers.AndroidSdkAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.AvdAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.GradleAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.IdeAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.KonanAnalyzer
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class StorageAnalyzerRepositoryImplTest {

    @Test
    fun `analyze all storage categories using real disk paths`() = runTest {
        val tempDir = TestEnvironment.createTempDir("storage_repo_test")
        try {
            val prefs = TestEnvironment.createPreferenceManagers(tempDir)
            val storagePaths = TestEnvironment.createSampleStorageLayout(tempDir)

            prefs.pathPreferenceManger.saveSdkPath(storagePaths.sdkPath)
            prefs.pathPreferenceManger.saveGradleUserHomePath(storagePaths.gradleHomePath)
            prefs.pathPreferenceManger.saveKonanFolderPath(storagePaths.konanPath)
            prefs.pathPreferenceManger.saveAvdLocationPath(storagePaths.avdPath)
            prefs.pathPreferenceManger.saveAndroidFolderPath(storagePaths.androidFolderPath)
            prefs.pathPreferenceManger.saveIdeGooglePath1(storagePaths.ideGooglePath)
            prefs.pathPreferenceManger.saveJdkPath1(storagePaths.jdkPath)

            val repository = StorageAnalyzerRepositoryImpl(
                pathPreferenceManger = prefs.pathPreferenceManger,
                ideAnalyzer = IdeAnalyzer(prefs.pathPreferenceManger),
                konanAnalyzer = KonanAnalyzer(prefs.pathPreferenceManger),
                avdAnalyzer = AvdAnalyzer(prefs.pathPreferenceManger),
                androidSdkAnalyzer = AndroidSdkAnalyzer(prefs.pathPreferenceManger),
                gradleAnalyzer = GradleAnalyzer(prefs.pathPreferenceManger)
            )

            val sdkInfo = repository.analyzeAndroidSdkData()
            assertTrue(sdkInfo.platformInfo.platforms.any { it.name.contains("android-35") })
            assertTrue(sdkInfo.buildToolInfo.buildTools.any { it.name.contains("35.0.0") })
            assertTrue(sdkInfo.ndkInfo.ndkItems.any { it.name.contains("27.0.12077973") })

            val gradleInfo = repository.analyzeGradleData()
            assertTrue(gradleInfo.wrapperInfo.wrapperItems.any { it.version.contains("8.10.2") })
            assertTrue(gradleInfo.gradleModulesInfo.libraries.isNotEmpty())

            val konanInfo = repository.analyzeKonanData()
            assertTrue(konanInfo.kotlinNativeInfo.kotlinNativeItems.isNotEmpty())
            assertTrue(konanInfo.dependenciesInfo.dependenciesItems.isNotEmpty())

            val avdInfo = repository.analyzeAvdData()
            assertTrue(avdInfo.avdItemList.any { it.name == "Pixel_8" })

            val ideInfo = repository.analyzeIdeData()
            assertTrue(ideInfo.totalInstallations > 0)

            val jdkInfo = repository.loadJdkInfo()
            assertTrue(jdkInfo.jdkItems.isNotEmpty())

            // Verify symlinked .konan folder resolves real target size
            val symlinkKonan = File(tempDir, "konan-symlink")
            Files.createSymbolicLink(symlinkKonan.toPath(), File(storagePaths.konanPath).toPath())
            prefs.pathPreferenceManger.saveKonanFolderPath(symlinkKonan.absolutePath)
            val symlinkKonanInfo = repository.analyzeKonanData()
            assertTrue(symlinkKonanInfo.totalSizeBytes > 0L)
            assertTrue(symlinkKonanInfo.kotlinNativeInfo.kotlinNativeItems.isNotEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
