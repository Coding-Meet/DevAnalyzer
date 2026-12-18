package com.meet.dev.analyzer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.rememberWindowState
import dev.nucleusframework.application.aotTraining
import dev.nucleusframework.application.nucleusApplication
import dev.nucleusframework.menu.macos.NativeMenuBar
import dev.nucleusframework.notification.common.NotificationManager
import dev.nucleusframework.tray.Tray
import dev.nucleusframework.window.material.MaterialDecoratedWindow
import dev.nucleusframework.window.material.MaterialTitleBar
import dev.nucleusframework.window.material.rememberMaterialTitleBarStyle
import dev.nucleusframework.window.tao.TaoScreenGeometry
import com.meet.dev.analyzer.data.datastore.AppPreferenceManager
import com.meet.dev.analyzer.di.initKoin
import com.meet.dev.analyzer.presentation.navigation.AppNavigation
import com.meet.dev.analyzer.presentation.screen.app.AppUiIntent
import com.meet.dev.analyzer.presentation.screen.app.AppViewModel
import com.meet.dev.analyzer.presentation.screen.app.components.UpdateDialog
import com.meet.dev.analyzer.presentation.screen.app.UpdateDialogState
import com.meet.dev.analyzer.presentation.theme.DevAnalyzerTheme
import com.meet.dev.analyzer.utility.analytics.AnalyticsEvent
import com.meet.dev.analyzer.utility.analytics.AnalyticsInitializer
import com.meet.dev.analyzer.utility.analytics.AnalyticsManager
import com.meet.dev.analyzer.utility.crash_report.AppLogger
import com.meet.dev.analyzer.utility.crash_report.CustomProperties
import com.meet.dev.analyzer.utility.platform.getDesktopOS
import com.meet.dev.analyzer.utility.platform.isMacOs
import io.github.vinceglb.filekit.FileKit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.qualifier.named

fun main(args: Array<String>) {
    val properties = CustomProperties.loadProperties()
    val appConfig = CustomProperties.createAppConfig(properties)
    val analyticsConfig = CustomProperties.createAnalyticsConfig(properties)
    initKoin(
        appConfig = appConfig,
        analyticsConfig = analyticsConfig,
    )
    FileKit.init(appId = "DevAnalyzer")

    //  Initialize PostHog once — before entering the Compose application block
    AnalyticsInitializer.initialize(
        apiKey = analyticsConfig.apiKey,
        host = analyticsConfig.host,
        isDebug = appConfig.appEnvironment.isDebug,
        appVersion = appConfig.version,
        operatingSystem = getDesktopOS().name,
    )
    nucleusApplication(args) {
        aotTraining()
        NotificationManager.initialize()
        val deepLinkEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
        onDeepLink { uri ->
            AppLogger.i("DeepLink") { "Received deep link: $uri" }
            deepLinkEvents.tryEmit(uri.toString())
        }
        val appPreferenceManager = koinInject<AppPreferenceManager>()
        val analyticsManager = koinInject<AnalyticsManager>()
        val analyticsScope = koinInject<CoroutineScope>(named("analyticsScope"))

        val windowWidth by appPreferenceManager.windowWidth.collectAsState()
        val windowHeight by appPreferenceManager.windowHeight.collectAsState()
        val windowPositionX by appPreferenceManager.windowPositionX.collectAsState()
        val windowPositionY by appPreferenceManager.windowPositionY.collectAsState()
        if (windowWidth == null || windowHeight == null) {
            return@nucleusApplication
        }
        val windowState = windowState(
            savedWidthDp = windowWidth!!,
            savedHeightDp = windowHeight!!,
            savedPositionX = windowPositionX,
            savedPositionY = windowPositionY
        )
        val isDarkMode by appPreferenceManager.isDarkMode.collectAsState(true)
        val useSystemAccentColor by appPreferenceManager.useSystemAccentColor.collectAsState(true)
        Tray(
            icon = if (isDarkMode) painterResource(Res.drawable.dark_mode_logo) else painterResource(
                Res.drawable.light_mode_logo
            ),
            tooltip = "DevAnalyzer",
        ) {
            Item("Project Analyzer") { deepLinkEvents.tryEmit("devanalyzer://project") }
            Item("Storage Analyzer") { deepLinkEvents.tryEmit("devanalyzer://storage") }
            Item("Workspace Analyzer") { deepLinkEvents.tryEmit("devanalyzer://workspace") }
            Item("Clean Build") { deepLinkEvents.tryEmit("devanalyzer://cleanbuild") }
            Divider()
            Item("Settings") { deepLinkEvents.tryEmit("devanalyzer://settings") }
            Divider()
            Item("Quit") {
                analyticsManager.capture(AnalyticsEvent.AppClosed)
                AnalyticsInitializer.flushAndClose()
                analyticsScope.cancel()
                exitApplication()
            }
        }
        DevAnalyzerTheme(
            darkTheme = isDarkMode,
            useSystemAccentColor = useSystemAccentColor,
        ) {
            val baseTitleBarStyle = rememberMaterialTitleBarStyle(MaterialTheme.colorScheme)
            val titleBarStyle = baseTitleBarStyle.copy(
                metrics = baseTitleBarStyle.metrics.copy(height = 34.dp)
            )
            MaterialDecoratedWindow(
                // Shutdown order: capture → flush → close → cancel scope → exit
                onCloseRequest = {
                    analyticsManager.capture(AnalyticsEvent.AppClosed)
                    AnalyticsInitializer.flushAndClose()
                    analyticsScope.cancel()
                    exitApplication()
                },
                state = windowState,
                title = "DevAnalyzer",
                icon = if (isDarkMode) painterResource(Res.drawable.dark_mode_logo) else painterResource(
                    Res.drawable.light_mode_logo
                ),
                minimumSize = DpSize(1024.dp, 768.dp),
                titleBarStyle = titleBarStyle,
            ) {
                MaterialTitleBar(
                    backgroundContent = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                        )
                    }
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
                val appViewModel = koinViewModel<AppViewModel>()
                val appUiState by appViewModel.appUiState.collectAsState()

                NativeMenuBar {
                    Menu("View") {
                        Item("Project Analyzer") { deepLinkEvents.tryEmit("devanalyzer://project") }
                        Item("Storage Analyzer") { deepLinkEvents.tryEmit("devanalyzer://storage") }
                        Item("Workspace Analyzer") { deepLinkEvents.tryEmit("devanalyzer://workspace") }
                        Item("Clean Build") { deepLinkEvents.tryEmit("devanalyzer://cleanbuild") }
                        Separator()
                        Item("Settings") { deepLinkEvents.tryEmit("devanalyzer://settings") }
                        Item("Toggle Dark Mode") {
                            appViewModel.handleIntent(AppUiIntent.ChangeTheme(appUiState.isDarkMode))
                        }
                    }
                    Menu("Help") {
                        Item("Check for Updates") {
                            appViewModel.openUpdateDialog()
                        }
                    }
                }

                //  app_opened: LaunchedEffect(Unit) fires exactly once per app session
                LaunchedEffect(Unit) {
                    analyticsManager.capture(AnalyticsEvent.AppOpened)
                }

                //  Theme super property auto-updates on every dark/light change
                LaunchedEffect(appUiState.isDarkMode) {
                    AnalyticsInitializer.updateTheme(appUiState.isDarkMode)
                }

                LaunchedEffect(appUiState.crashReportingEnabled) {
                    CustomProperties.setupCrashReporting(
                        appConfig = appConfig,
                        isCrashReportEnabled = appUiState.crashReportingEnabled
                    )
                }
                LaunchedEffect(appUiState.isLocalLogsEnabled) {
                    CustomProperties.setupLocalLogs(
                        isLocalLogsEnabled = appUiState.isLocalLogsEnabled
                    )
                }

                AppNavigation(
                    isDarkMode = appUiState.isDarkMode,
                    onThemeChange = {
                        appViewModel.handleIntent(AppUiIntent.ChangeTheme(appUiState.isDarkMode))
                    },
                    deepLinkFlow = deepLinkEvents.asSharedFlow(),
                    updateDialogWithNavigation = { currentNavigationItem ->
                        val updateState = appViewModel.updateDialogState
                        if (updateState is UpdateDialogState.Available && currentNavigationItem != null) {
                            LaunchedEffect(updateState) {
                                appViewModel.trackUpdateDialogShown()
                            }
                            UpdateDialog(
                                state = updateState,
                                onDismiss = {
                                    appViewModel.trackUpdateDismissed()
                                    appViewModel.closeUpdateDialog()
                                },
                                onUpdateClicked = {
                                    appViewModel.trackUpdateClicked()
                                },
                                onInstallUpdate = {
                                    appViewModel.installUpdate()
                                },
                            )
                        }
                    }
                )

                LaunchedEffect(windowState) {
                    snapshotFlow { windowState.position }
                        .collect { position ->
                            appViewModel.saveWindowPosition(position = position)
                        }
                }
                LaunchedEffect(windowState) {
                    snapshotFlow { windowState.size }
                        .collect { size ->
                            appViewModel.saveWindowWidthHeight(
                                width = size.width.value,
                                height = size.height.value,
                            )
                        }
                }
            }
        }
    }
}


@Composable
private fun windowState(
    savedWidthDp: Dp,
    savedHeightDp: Dp,
    savedPositionX: Dp?,
    savedPositionY: Dp?
): WindowState {
    val workAreaPx = TaoScreenGeometry.primaryMonitorWorkAreaPx()
    val scale = TaoScreenGeometry.primaryMonitorScaleFactor().coerceAtLeast(1f)
    val maxWidth = if (workAreaPx != null && workAreaPx.size >= 4) {
        (workAreaPx[2] / scale).dp
    } else {
        1920.dp
    }
    val maxHeight = if (workAreaPx != null && workAreaPx.size >= 4) {
        (workAreaPx[3] / scale).dp
    } else {
        1080.dp
    }

    val width = savedWidthDp.coerceAtMost(maxWidth)
    val height = savedHeightDp.coerceAtMost(maxHeight)

    val xPos = savedPositionX
        ?.coerceIn(0.dp, (maxWidth - width).coerceAtLeast(minimumValue = 0.dp))
        ?: Dp.Unspecified

    val yPos = savedPositionY
        ?.coerceIn(0.dp, (maxHeight - height).coerceAtLeast(minimumValue = 0.dp))
        ?: Dp.Unspecified

    val position = if (xPos != Dp.Unspecified && yPos != Dp.Unspecified) {
        WindowPosition.Absolute(
            x = xPos,
            y = yPos,
        )
    } else {
        WindowPosition.PlatformDefault
    }

    val windowState = rememberWindowState(
        size = DpSize(width, height),
        position = position,
    )
    return windowState
}