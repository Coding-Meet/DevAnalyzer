package com.meet.dev.analyzer.presentation.screen.setting

import com.meet.dev.analyzer.data.models.setting.PathPickerType

sealed interface SettingsUiIntent {
    data class UpdateAndroidSdkPath(val path: String) : SettingsUiIntent
    data class UpdateGradleHomePath(val path: String) : SettingsUiIntent
    data class UpdateAvdLocationPath(val path: String) : SettingsUiIntent
    data class UpdateAndroidFolderPath(val path: String) : SettingsUiIntent
    data class UpdateKonanFolderPath(val path: String) : SettingsUiIntent

    data class UpdateJdkPath1(val path: String) : SettingsUiIntent
    data class UpdateJdkPath2(val path: String) : SettingsUiIntent
    data class UpdateJdkPath3(val path: String) : SettingsUiIntent

    data class UpdateIdeJetBrains1(val path: String) : SettingsUiIntent
    data class UpdateIdeJetBrains2(val path: String) : SettingsUiIntent
    data class UpdateIdeJetBrains3(val path: String) : SettingsUiIntent

    data class UpdateIdeGoogle1(val path: String) : SettingsUiIntent
    data class UpdateIdeGoogle2(val path: String) : SettingsUiIntent
    data class UpdateIdeGoogle3(val path: String) : SettingsUiIntent

    data class ToggleCrashReporting(val enabled: Boolean) : SettingsUiIntent
    data class ToggleLocalLogs(val enabled: Boolean) : SettingsUiIntent
    data class ToggleAnalytics(val enabled: Boolean) : SettingsUiIntent
    data class ToggleSystemAccentColor(val enabled: Boolean) : SettingsUiIntent

    data object ShowCrashLogDialog : SettingsUiIntent
    data object DismissCrashLogDialog : SettingsUiIntent

    data object CheckForUpdates : SettingsUiIntent
    data class ShowPathPicker(val path: String, val type: PathPickerType?) : SettingsUiIntent
    data class SaveReviewVersion(val version: String, val rating: Int) : SettingsUiIntent

    // Analytics event trackers
    data object TrackSettingsOpened : SettingsUiIntent
    data object TrackGitHubSponsor : SettingsUiIntent
    data object TrackBuyMeCoffee : SettingsUiIntent
    data object TrackPaypal : SettingsUiIntent
    data object TrackReviewPromptShown : SettingsUiIntent
    data object TrackFeedbackOpened : SettingsUiIntent
    data object TrackFeedbackCancelled : SettingsUiIntent
}
