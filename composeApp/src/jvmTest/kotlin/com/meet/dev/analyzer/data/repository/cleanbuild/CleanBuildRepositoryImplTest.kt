package com.meet.dev.analyzer.data.repository.cleanbuild

import com.meet.dev.analyzer.TestEnvironment
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CleanBuildRepositoryImplTest {

    private val repository = CleanBuildRepositoryImpl()

    @Test
    fun `scanProjects finds real build folders in workspace`() = runTest {
        val tempRoot = TestEnvironment.createTempDir("cleanbuild_repo_test")
        try {
            val projectDir = TestEnvironment.createSampleGradleProject(tempRoot, "RealSampleProject")
            val progressUpdates = mutableListOf<Pair<Float, String>>()

            val results = repository.scanProjects(tempRoot.absolutePath) { progress, status ->
                progressUpdates.add(progress to status)
            }

            assertEquals(1, results.size)
            val projectInfo = results.first()
            assertEquals("RealSampleProject", projectInfo.projectName)
            assertEquals(projectDir.absolutePath, projectInfo.projectPath)
            assertTrue(projectInfo.modules.isNotEmpty())
            assertTrue(projectInfo.sizeBytes > 0L)
            assertTrue(progressUpdates.any { it.first == 1f && it.second == "Scan completed" })
            assertTrue(File(projectInfo.modules.first().path).exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
