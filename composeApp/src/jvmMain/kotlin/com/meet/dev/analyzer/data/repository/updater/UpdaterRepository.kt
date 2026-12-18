package com.meet.dev.analyzer.data.repository.updater

import com.meet.dev.analyzer.data.models.updater.GitHubRelease

interface UpdaterRepository {
    suspend fun checkForUpdates(): Result<GitHubRelease?>
    fun isInAppUpdateSupported(): Boolean
    suspend fun downloadAndInstallUpdate(onProgress: (Float) -> Unit = {}): Result<Unit>
}
