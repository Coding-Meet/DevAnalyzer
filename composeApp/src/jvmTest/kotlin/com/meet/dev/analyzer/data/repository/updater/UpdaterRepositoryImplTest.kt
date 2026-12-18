package com.meet.dev.analyzer.data.repository.updater

import com.meet.dev.analyzer.TestEnvironment
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class UpdaterRepositoryImplTest {

    @Test
    fun `checkForUpdates parses GitHubRelease from local http server`() = runTest {
        val releaseJson = """
            {
              "tag_name": "v2.0.0",
              "name": "DevAnalyzer 2.0.0",
              "body": "Release notes",
              "html_url": "https://github.com/example/DevAnalyzer/releases/tag/v2.0.0",
              "published_at": "2026-01-01T00:00:00Z",
              "assets": []
            }
        """.trimIndent()

        val server = TestEnvironment.startLocalHttpServer { exchange ->
            val bytes = releaseJson.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        try {
            val port = server.address.port
            val config = TestEnvironment.createDesktopConfig(
                updaterUrl = "http://127.0.0.1:$port/releases/latest"
            )
            val repository = UpdaterRepositoryImpl(config)

            val result = repository.checkForUpdates()
            assertTrue(result.isSuccess)
            val release = result.getOrNull()
            assertNotNull(release)
            assertEquals("v2.0.0", release.tagName)
            assertEquals("Release notes", release.body)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `checkForUpdates returns failure on http 404`() = runTest {
        val server = TestEnvironment.startLocalHttpServer { exchange ->
            val bytes = "Not found".toByteArray()
            exchange.sendResponseHeaders(404, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        try {
            val port = server.address.port
            val config = TestEnvironment.createDesktopConfig(
                updaterUrl = "http://127.0.0.1:$port/releases/latest"
            )
            val repository = UpdaterRepositoryImpl(config)

            val result = repository.checkForUpdates()
            assertTrue(result.isFailure)
        } finally {
            server.stop(0)
        }
    }
}
