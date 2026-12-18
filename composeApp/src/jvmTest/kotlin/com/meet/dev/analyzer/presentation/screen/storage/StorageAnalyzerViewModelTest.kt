package com.meet.dev.analyzer.presentation.screen.storage

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.data.repository.storage.StorageAnalyzerRepositoryImpl
import com.meet.dev.analyzer.data.repository.storage.helpers.AndroidSdkAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.AvdAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.GradleAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.IdeAnalyzer
import com.meet.dev.analyzer.data.repository.storage.helpers.KonanAnalyzer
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
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class StorageAnalyzerViewModelTest {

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
    fun `StorageAnalyzerViewModel loads storage data from real configured paths`() = runTest {
        val tempDir = TestEnvironment.createTempDir("storage_vm_test")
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
            val viewModel = StorageAnalyzerViewModel(
                storageAnalyzerRepository = repository,
                analyticsManager = NoOpAnalyticsManager()
            )

            TestEnvironment.waitUntil(timeoutMs = 30_000) {
                val state = viewModel.uiState.value
                !state.isScanning && state.storageAnalyzerInfo != null
            }

            val state = viewModel.uiState.value
            assertFalse(state.isScanning)
            assertNull(state.error)
            val info = assertNotNull(state.storageAnalyzerInfo)
            assertTrue(info.androidSdkInfo.platformInfo.platforms.isNotEmpty())
            assertTrue(info.gradleInfo.wrapperInfo.wrapperItems.isNotEmpty())
            assertTrue(info.konanInfo.kotlinNativeInfo.kotlinNativeItems.isNotEmpty())
            assertTrue(info.androidAvdInfo.avdItemList.isNotEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
