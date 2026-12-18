package com.meet.dev.analyzer.presentation.screen.app

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.data.repository.updater.UpdaterRepositoryImpl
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
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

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
    fun `AppViewModel detects newer release and updates preferences`() = runTest {
        val tempDir = TestEnvironment.createTempDir("app_vm_test")
        val server = TestEnvironment.startLocalHttpServer { exchange ->
            val json = """
                {
                  "tag_name": "v2.5.0",
                  "name": "DevAnalyzer 2.5.0",
                  "body": "Notes",
                  "html_url": "https://example.com/release",
                  "published_at": "2026-01-01T00:00:00Z",
                  "assets": []
                }
            """.trimIndent().toByteArray()
            exchange.sendResponseHeaders(200, json.size.toLong())
            exchange.responseBody.use { it.write(json) }
        }
        try {
            val prefs = TestEnvironment.createPreferenceManagers(tempDir)
            val config = TestEnvironment.createDesktopConfig(
                version = "1.3.0",
                updaterUrl = "http://127.0.0.1:${server.address.port}/releases/latest"
            )
            val updaterRepo = UpdaterRepositoryImpl(config)
            val viewModel = AppViewModel(
                appPreferenceManager = prefs.appPreferenceManager,
                updaterRepository = updaterRepo,
                analyticsManager = NoOpAnalyticsManager(),
                appConfig = config
            )

            // Wait for CIO request on Dispatchers.IO
            TestEnvironment.waitUntil {
                viewModel.updateDialogState is UpdateDialogState.Available
            }
            val state = assertIs<UpdateDialogState.Available>(viewModel.updateDialogState)
            assertEquals("v2.5.0", state.version)

            viewModel.closeUpdateDialog()
            assertNull(viewModel.updateDialogState)

            prefs.appPreferenceManager.saveTheme(true)
            TestEnvironment.waitUntil {
                viewModel.appUiState.value.isDarkMode
            }
            assertEquals(true, viewModel.appUiState.value.isDarkMode)
        } finally {
            server.stop(0)
            tempDir.deleteRecursively()
        }
    }
}
