package com.meet.dev.analyzer.utility.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.nucleusframework.application.LocalNucleusWindow
import dev.nucleusframework.energymanager.AwakeHandle
import dev.nucleusframework.energymanager.AwakeMode
import dev.nucleusframework.energymanager.EnergyManager
import dev.nucleusframework.notification.common.notification
import dev.nucleusframework.taskbarprogress.tao.hideTaskbarProgress
import dev.nucleusframework.taskbarprogress.tao.requestTaskbarAttention
import dev.nucleusframework.taskbarprogress.tao.showTaskbarIndeterminate
import dev.nucleusframework.taskbarprogress.tao.showTaskbarProgress

/**
 * Syncs scan progress to the OS taskbar / macOS Dock icon, keeps the system awake
 * while scanning, and posts a native notification if a scan finishes while unfocused.
 */
@Composable
fun ObserveScanFeedback(
    isScanning: Boolean,
    progress: Float,
    scanName: String,
    hasError: Boolean = false,
) {
    val window = LocalNucleusWindow.current
    var wasScanning by remember { mutableStateOf(false) }
    var awakeHandle by remember { mutableStateOf<AwakeHandle?>(null) }

    LaunchedEffect(isScanning, progress, hasError) {
        if (isScanning) {
            wasScanning = true
            if (awakeHandle == null && EnergyManager.isAvailable()) {
                awakeHandle = EnergyManager.acquireAwake(AwakeMode.SYSTEM_ONLY)
            }
            if (progress <= 0f) {
                window.showTaskbarIndeterminate()
            } else {
                window.showTaskbarProgress(progress.toDouble().coerceIn(0.0, 1.0))
            }
        } else if (wasScanning) {
            wasScanning = false
            awakeHandle?.close()
            awakeHandle = null
            window.hideTaskbarProgress()
            if (!window.isFocused) {
                window.requestTaskbarAttention()
                notification(
                    title = if (hasError) "$scanName Failed" else "$scanName Complete",
                    message = if (hasError) {
                        "An error occurred during $scanName."
                    } else {
                        "Your $scanName results are ready in DevAnalyzer."
                    }
                ).send()
            }
        }
    }

    DisposableEffect(window) {
        onDispose {
            awakeHandle?.close()
            awakeHandle = null
            if (wasScanning) {
                window.hideTaskbarProgress()
            }
        }
    }
}
