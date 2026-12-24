package com.dmonly.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonly.app.engine.AppUpdater
import com.dmonly.app.engine.GitHubRelease
import com.dmonly.app.ui.theme.DmOnlyGeometry
import com.dmonly.app.ui.theme.DmOnlyIcons
import com.dmonly.app.ui.theme.DmOnlyTheme
import java.io.File

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val version: String) : UpdateUiState
    data class Available(val release: GitHubRelease) : UpdateUiState
    data class Downloading(val release: GitHubRelease, val percent: Int) : UpdateUiState
    data class ReadyToInstall(val release: GitHubRelease, val apkFile: File) : UpdateUiState
    data class NeedsInstallPermission(val release: GitHubRelease, val apkFile: File) : UpdateUiState
    data class NoApkAsset(val release: GitHubRelease) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

@Composable
fun UpdateCard(
    currentVersion: String,
    savedRepo: String,
    uiState: UpdateUiState,
    onSaveRepo: (String) -> Boolean,
    onCheckUpdates: (String) -> Unit,
    onDownloadUpdate: (GitHubRelease) -> Unit,
    onInstallUpdate: (GitHubRelease, File) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onOpenReleasePage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DmOnlyTheme.colors
    val haptics = rememberHapticController()
    var repoDraft by remember(savedRepo) { mutableStateOf(savedRepo) }
    var repoError by remember { mutableStateOf<String?>(null) }
    var focused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (focused) colors.accentViolet else colors.border,
        animationSpec = tween(140),
        label = "repoBorder"
    )

    val saveAndValidate: () -> Boolean = {
        if (onSaveRepo(repoDraft)) {
            repoError = null
            true
        } else {
            haptics.reject()
            repoError = "Use owner/repo or GitHub URL"
            false
        }
    }

    NeoCard(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = colors.surface
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "Updates",
                    style = DmOnlyTheme.typography.cardTitle.copy(color = colors.ink)
                )
                NeoBadgePill(
                    text = "v$currentVersion",
                    backgroundColor = colors.surfaceAlt,
                    contentColor = colors.ink
                )
            }

            BasicText(
                text = "GitHub repository (only contacted when you tap Check).",
                style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkSecondary)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(DmOnlyGeometry.ButtonShape)
                        .background(colors.surfaceAlt, DmOnlyGeometry.ButtonShape)
                        .border(if (focused) 2.5.dp else DmOnlyGeometry.BorderWidth, borderColor, DmOnlyGeometry.ButtonShape)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (repoDraft.isEmpty()) {
                        BasicText(
                            text = "username/DMbox",
                            style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = repoDraft,
                        onValueChange = {
                            repoDraft = it
                            repoError = null
                        },
                        singleLine = true,
                        textStyle = DmOnlyTheme.typography.bodySmall.copy(color = colors.ink),
                        cursorBrush = SolidColor(colors.ink),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (saveAndValidate()) {
                                haptics.confirm()
                                onCheckUpdates(repoDraft)
                            }
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused }
                    )
                }

                NeoButton(
                    text = "Save",
                    backgroundColor = colors.surfaceAlt,
                    contentColor = colors.ink,
                    hapticOnPress = false,
                    onClick = {
                        if (saveAndValidate()) haptics.confirm()
                    }
                )
            }

            if (repoError != null) {
                BasicText(
                    text = repoError.orEmpty(),
                    style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.accentBrandCoral)
                )
            }

            // Primary check action
            val isBusy = uiState is UpdateUiState.Checking || uiState is UpdateUiState.Downloading
            NeoButton(
                text = when (uiState) {
                    is UpdateUiState.Checking -> "Checking GitHub..."
                    is UpdateUiState.Downloading -> "Downloading ${uiState.percent}%"
                    else -> "Check updates"
                },
                icon = if (isBusy) null else DmOnlyIcons.Bolt,
                backgroundColor = colors.accentViolet,
                contentColor = colors.inkOnViolet,
                enabled = !isBusy,
                onClick = {
                    if (saveAndValidate()) onCheckUpdates(repoDraft)
                },
                modifier = Modifier.fillMaxWidth()
            )

            // State feedback area
            when (uiState) {
                UpdateUiState.Idle -> {
                    BasicText(
                        text = "Manual check only • zero background polling.",
                        style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary)
                    )
                }

                UpdateUiState.Checking -> {
                    BasicText(
                        text = "Contacting api.github.com/repos/...",
                        style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary)
                    )
                }

                is UpdateUiState.UpToDate -> {
                    NeoBadgePill(
                        text = "Up to date (v${uiState.version})",
                        icon = DmOnlyIcons.Check,
                        backgroundColor = colors.accentLime
                    )
                }

                is UpdateUiState.Available -> {
                    val release = uiState.release
                    val sizeLabel = release.apkAsset?.let { AppUpdater.formatBytes(it.sizeBytes) } ?: "APK"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(DmOnlyGeometry.ButtonShape)
                            .background(colors.surfaceAlt, DmOnlyGeometry.ButtonShape)
                            .border(1.6.dp, colors.border, DmOnlyGeometry.ButtonShape)
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NeoBadgePill(
                                    text = "New: v${release.versionName}",
                                    backgroundColor = colors.accentLime
                                )
                                BasicText(
                                    text = sizeLabel,
                                    style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary)
                                )
                            }
                            if (release.notes.isNotBlank()) {
                                BasicText(
                                    text = release.notes,
                                    style = DmOnlyTheme.typography.bodySmall.copy(color = colors.ink),
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            NeoButton(
                                text = "Download & install",
                                icon = DmOnlyIcons.ExternalLink,
                                backgroundColor = colors.accentLime,
                                onClick = { onDownloadUpdate(release) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            BasicText(
                                text = "Must match current signing key to upgrade in-place.",
                                style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary)
                            )
                        }
                    }
                }

                is UpdateUiState.Downloading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(DmOnlyGeometry.BadgeShape)
                            .drawBehind {
                                drawRoundRect(
                                    color = colors.surfaceAlt,
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                )
                                val frac = (uiState.percent.coerceIn(0, 100)) / 100f
                                val fillW = size.width * frac
                                if (fillW > 0f) {
                                    drawRoundRect(
                                        color = colors.accentLime,
                                        size = Size(fillW, size.height),
                                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                    )
                                }
                                drawRoundRect(
                                    color = colors.border,
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                            }
                    )
                }

                is UpdateUiState.NeedsInstallPermission -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BasicText(
                            text = "Downloaded v${uiState.release.versionName}. Allow DMbox to install updates once.",
                            style = DmOnlyTheme.typography.bodySmall.copy(color = colors.ink)
                        )
                        NeoButton(
                            text = "Allow install source",
                            icon = DmOnlyIcons.ExternalLink,
                            backgroundColor = colors.accentAmber,
                            onClick = onOpenInstallPermission,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                is UpdateUiState.ReadyToInstall -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeoBadgePill(
                            text = "Ready: v${uiState.release.versionName}",
                            icon = DmOnlyIcons.Check,
                            backgroundColor = colors.accentLime
                        )
                        NeoButton(
                            text = "Install update",
                            backgroundColor = colors.accentLime,
                            onClick = { onInstallUpdate(uiState.release, uiState.apkFile) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                is UpdateUiState.NoApkAsset -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BasicText(
                            text = "Release v${uiState.release.versionName} is live, but has no .apk asset attached yet.",
                            style = DmOnlyTheme.typography.bodySmall.copy(color = colors.ink)
                        )
                        if (uiState.release.htmlUrl.isNotBlank()) {
                            NeoButton(
                                text = "Open release page",
                                icon = DmOnlyIcons.ExternalLink,
                                backgroundColor = colors.accentAmber,
                                onClick = { onOpenReleasePage(uiState.release.htmlUrl) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                is UpdateUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(DmOnlyGeometry.ButtonShape)
                            .background(colors.accentCoral, DmOnlyGeometry.ButtonShape)
                            .border(1.5.dp, colors.border, DmOnlyGeometry.ButtonShape)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        BasicText(
                            text = uiState.message,
                            style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkOnAccent)
                        )
                    }
                }
            }
        }
    }
}
