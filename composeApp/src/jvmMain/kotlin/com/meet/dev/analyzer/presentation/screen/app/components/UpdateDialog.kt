package com.meet.dev.analyzer.presentation.screen.app.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.meet.dev.analyzer.presentation.screen.app.UpdateDialogState
import com.meet.dev.analyzer.presentation.theme.DevAnalyzerTheme
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownTypography
import java.awt.Cursor

@Composable
fun UpdateDialog(
    state: UpdateDialogState.Available,
    onDismiss: () -> Unit,
    onUpdateClicked: () -> Unit,
    onInstallUpdate: () -> Unit = {},
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        UpdateDialogContent(
            state = state,
            onDismiss = onDismiss,
            onUpdateClicked = onUpdateClicked,
            onInstallUpdate = onInstallUpdate,
        )
    }
}

@Composable
private fun UpdateDialogContent(
    state: UpdateDialogState.Available,
    onDismiss: () -> Unit,
    onUpdateClicked: () -> Unit,
    onInstallUpdate: () -> Unit = {},
) {
    Card(
            modifier = Modifier
                .width(480.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {

                // Header
                val headerBg = MaterialTheme.colorScheme.primaryContainer
                val headerIcon = Icons.Default.SystemUpdate
                val headerIconTint = MaterialTheme.colorScheme.primary
                val headerTitle = "Update Available"
                val headerSubtitle = "Version ${state.version} is ready"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBg)
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = null,
                            tint = headerIconTint,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = headerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.pointerHoverIcon(
                            PointerIcon(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR))
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Body content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val uriHandler = LocalUriHandler.current
                    Icon(
                        imageVector = Icons.Default.NewReleases,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "A new version (${state.version}) is available!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    if (state.releaseNotes.isNotBlank()) {
                        Text(
                            text = "What's New:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Start
                        )
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                val scrollState = rememberScrollState()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(scrollState)
                                ) {
                                    Markdown(
                                        content = state.releaseNotes,
                                        typography = markdownTypography(
                                            h1 = MaterialTheme.typography.titleMedium,
                                            h2 = MaterialTheme.typography.titleSmall,
                                            h3 = MaterialTheme.typography.bodyMedium,
                                            h4 = MaterialTheme.typography.bodyMedium,
                                            h5 = MaterialTheme.typography.bodySmall,
                                            h6 = MaterialTheme.typography.bodySmall,
                                            paragraph = MaterialTheme.typography.bodySmall,
                                            text = MaterialTheme.typography.bodySmall,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    if (state.isDownloading) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { state.downloadProgress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Downloading update (${(state.downloadProgress * 100).toInt()}%)...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!state.downloadError.isNullOrBlank()) {
                        Text(
                            text = state.downloadError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (state.isInAppUpdateSupported) {
                        Button(
                            onClick = {
                                onUpdateClicked()
                                onInstallUpdate()
                            },
                            enabled = !state.isDownloading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .pointerHoverIcon(PointerIcon(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR))),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(
                                text = if (state.isDownloading) "Downloading..." else "Install & Restart",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onUpdateClicked()
                                uriHandler.openUri(state.htmlUrl)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .pointerHoverIcon(PointerIcon(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR))),
                        ) {
                            Text("Open Release Page", style = MaterialTheme.typography.titleSmall)
                        }
                    } else {
                        Button(
                            onClick = {
                                onUpdateClicked()
                                uriHandler.openUri(state.htmlUrl)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .pointerHoverIcon(PointerIcon(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR))),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("Open Release Page", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }

private val previewReleaseNotes = """
    ## What's New
    - Added **in-app update** download and install support
    - Improved **Storage Analyzer** scan performance
    - Fixed minor UI alignment issues
""".trimIndent()

@Preview
@Composable
private fun UpdateDialogInAppUpdatePreview() {
    DevAnalyzerTheme(darkTheme = false, useSystemAccentColor = false) {
        UpdateDialogContent(
            state = UpdateDialogState.Available(
                version = "v1.5.0",
                releaseNotes = previewReleaseNotes,
                htmlUrl = "https://github.com/Coding-Meet/DevAnalyzer/releases/tag/v1.5.0",
                isInAppUpdateSupported = true,
            ),
            onDismiss = {},
            onUpdateClicked = {},
        )
    }
}

@Preview
@Composable
private fun UpdateDialogDownloadingPreview() {
    DevAnalyzerTheme(darkTheme = true, useSystemAccentColor = false) {
        UpdateDialogContent(
            state = UpdateDialogState.Available(
                version = "v1.5.0",
                releaseNotes = previewReleaseNotes,
                htmlUrl = "https://github.com/Coding-Meet/DevAnalyzer/releases/tag/v1.5.0",
                isInAppUpdateSupported = true,
                isDownloading = true,
                downloadProgress = 0.65f,
            ),
            onDismiss = {},
            onUpdateClicked = {},
        )
    }
}

@Preview
@Composable
private fun UpdateDialogErrorPreview() {
    DevAnalyzerTheme(darkTheme = false, useSystemAccentColor = false) {
        UpdateDialogContent(
            state = UpdateDialogState.Available(
                version = "v1.5.0",
                releaseNotes = previewReleaseNotes,
                htmlUrl = "https://github.com/Coding-Meet/DevAnalyzer/releases/tag/v1.5.0",
                isInAppUpdateSupported = true,
                downloadError = "Update feed not found on GitHub release. Please use Open Release Page.",
            ),
            onDismiss = {},
            onUpdateClicked = {},
        )
    }
}