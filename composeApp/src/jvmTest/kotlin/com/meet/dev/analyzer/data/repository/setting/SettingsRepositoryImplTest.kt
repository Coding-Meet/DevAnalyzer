package com.meet.dev.analyzer.data.repository.setting

import com.meet.dev.analyzer.TestEnvironment
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsRepositoryImplTest {

    @Test
    fun `save and read real paths and preference flags`() = runTest {
        val tempDir = TestEnvironment.createTempDir("settings_repo_test")
        try {
            val prefs = TestEnvironment.createPreferenceManagers(tempDir)
            val storagePaths = TestEnvironment.createSampleStorageLayout(tempDir)
            val repository = SettingsRepositoryImpl(
                pathPreferenceManger = prefs.pathPreferenceManger,
                appPreferenceManager = prefs.appPreferenceManager
            )

            repository.saveSdkPath(storagePaths.sdkPath)
            repository.saveGradleUserHomePath(storagePaths.gradleHomePath)
            repository.saveAvdLocationPath(storagePaths.avdPath)
            repository.saveAndroidFolderPath(storagePaths.androidFolderPath)
            repository.saveKonanFolderPath(storagePaths.konanPath)
            repository.saveJdkPath1(storagePaths.jdkPath)
            repository.saveIdeGooglePath1(storagePaths.ideGooglePath)
            repository.setCrashReporting(false)
            repository.setLocalLogs(true)
            repository.setAnalyticsEnabled(false)
            repository.saveLastSubmittedReviewVersion("1.3.0")

            val savedPaths = repository.pathSettings.first()
            assertEquals(storagePaths.sdkPath, savedPaths.sdkPath)
            assertEquals(storagePaths.gradleHomePath, savedPaths.gradleUserHomePath)
            assertEquals(storagePaths.avdPath, savedPaths.avdLocationPath)
            assertEquals(storagePaths.androidFolderPath, savedPaths.androidFolderPath)
            assertEquals(storagePaths.konanPath, savedPaths.konanFolderPath)
            assertEquals(storagePaths.jdkPath, savedPaths.jdkPath1)
            assertEquals(storagePaths.ideGooglePath, savedPaths.ideGoogle1)
            assertEquals(false, repository.crashReportingEnabled.first())
            assertEquals(true, repository.localLogsEnabled.first())
            assertEquals(false, repository.analyticsEnabled.first())
            assertEquals("1.3.0", repository.lastSubmittedReviewVersion.first())
            assertEquals(File(storagePaths.sdkPath).exists(), true)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
