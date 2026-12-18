package com.meet.dev.analyzer.data.repository.updater

import com.meet.dev.analyzer.data.models.updater.GitHubRelease
import com.meet.dev.analyzer.utility.platform.DesktopConfig
import dev.nucleusframework.nativehttp.ktor.installNativeSsl
import dev.nucleusframework.updater.NucleusUpdater
import dev.nucleusframework.updater.UpdateResult
import dev.nucleusframework.updater.provider.GitHubProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class UpdaterRepositoryImpl(
    private val appConfig: DesktopConfig,
) : UpdaterRepository {
    private val json = Json { ignoreUnknownKeys = true }

    private val nucleusUpdater by lazy {
        NucleusUpdater {
            provider = GitHubProvider("Coding-Meet", "DevAnalyzer")
            differentialDownload = true
        }
    }

    override suspend fun checkForUpdates(): Result<GitHubRelease?> = withContext(Dispatchers.IO) {
        val isLocalTestUrl = appConfig.updaterUrl.contains("127.0.0.1") ||
            appConfig.updaterUrl.contains("localhost")

        if (!isLocalTestUrl && nucleusUpdater.isUpdateSupported()) {
            return@withContext when (val result = nucleusUpdater.checkForUpdates()) {
                is UpdateResult.Available -> {
                    val info = result.info
                    Result.success(
                        GitHubRelease(
                            tagName = "v${info.version.removePrefix("v")}",
                            htmlUrl = "https://github.com/Coding-Meet/DevAnalyzer/releases/tag/v${info.version.removePrefix("v")}",
                            body = "Release ${info.version} (${info.releaseDate})"
                        )
                    )
                }
                is UpdateResult.NotAvailable -> Result.success(null)
                is UpdateResult.Error -> Result.failure(Exception(result.toString()))
            }
        }

        val client = HttpClient(CIO) {
            installNativeSsl()
        }
        try {
            val response = client.get(appConfig.updaterUrl) {
                // Add a user agent header so GitHub API doesn't reject us
                headers.append("User-Agent", "DevAnalyzer-Updater")
            }
            if (response.status.value == 200) {
                val bodyText = response.bodyAsText()
                val release = json.decodeFromString<GitHubRelease>(bodyText)
                Result.success(release)
            } else {
                Result.failure(Exception("HTTP Error: ${response.status.value}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            client.close()
        }
    }

    override fun isInAppUpdateSupported(): Boolean = nucleusUpdater.isUpdateSupported()

    override suspend fun downloadAndInstallUpdate(onProgress: (Float) -> Unit): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                if (!nucleusUpdater.isUpdateSupported()) {
                    return@withContext Result.failure(IllegalStateException("Auto-update is only supported in packaged builds"))
                }
                when (val result = nucleusUpdater.checkForUpdates()) {
                    is UpdateResult.Available -> {
                        var downloadedFile: java.io.File? = null
                        nucleusUpdater.downloadUpdate(result.info).collect { progress ->
                            onProgress((progress.percent / 100.0).toFloat().coerceIn(0f, 1f))
                            if (progress.file != null) {
                                downloadedFile = progress.file
                            }
                        }
                        val file = downloadedFile
                            ?: return@withContext Result.failure(IllegalStateException("Update file missing after download"))
                        nucleusUpdater.installAndRestart(file)
                        Result.success(Unit)
                    }
                    is UpdateResult.NotAvailable -> Result.success(Unit)
                    is UpdateResult.Error -> Result.failure(Exception(result.toString()))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
