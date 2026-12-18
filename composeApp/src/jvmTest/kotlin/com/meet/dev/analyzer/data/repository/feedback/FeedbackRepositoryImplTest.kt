package com.meet.dev.analyzer.data.repository.feedback

import com.meet.dev.analyzer.TestEnvironment
import com.meet.dev.analyzer.data.models.feedback.FeedbackData
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

class FeedbackRepositoryImplTest {

    @Test
    fun `submitFeedback succeeds against local http endpoint`() = runTest {
        var receivedBody = ""
        val server = TestEnvironment.startLocalHttpServer { exchange ->
            receivedBody = exchange.requestBody.bufferedReader().readText()
            val response = "ok".toByteArray()
            exchange.sendResponseHeaders(200, response.size.toLong())
            exchange.responseBody.use { it.write(response) }
        }
        try {
            val port = server.address.port
            val config = TestEnvironment.createDesktopConfig(
                feedbackUrl = "http://127.0.0.1:$port/feedback"
            )
            val repository = FeedbackRepositoryImpl(config)

            val result = repository.submitFeedback(
                FeedbackData(
                    rating = 5,
                    name = "Meet",
                    likesAndImprovements = "Great real-path analysis",
                    mostUsedFeatures = listOf("Project Analyzer", "Workspace"),
                    futureFeatures = "More charts",
                    systemInfo = "macOS",
                    email = "meet@example.com"
                )
            )

            assertTrue(result.isSuccess)
            assertTrue(receivedBody.contains("Meet"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `submitFeedback returns failure on non-2xx http response`() = runTest {
        val server = TestEnvironment.startLocalHttpServer { exchange ->
            val response = "error".toByteArray()
            exchange.sendResponseHeaders(500, response.size.toLong())
            exchange.responseBody.use { it.write(response) }
        }
        try {
            val port = server.address.port
            val config = TestEnvironment.createDesktopConfig(
                feedbackUrl = "http://127.0.0.1:$port/feedback"
            )
            val repository = FeedbackRepositoryImpl(config)

            val result = repository.submitFeedback(
                FeedbackData(
                    rating = 3,
                    name = "Meet",
                    likesAndImprovements = "Test",
                    mostUsedFeatures = emptyList(),
                    futureFeatures = "",
                    systemInfo = "macOS",
                    email = ""
                )
            )

            assertTrue(result.isFailure)
        } finally {
            server.stop(0)
        }
    }
}
