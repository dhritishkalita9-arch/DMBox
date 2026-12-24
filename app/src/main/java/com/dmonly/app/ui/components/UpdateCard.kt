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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonly.app.ui.theme.DmOnlyGeometry
import com.dmonly.app.ui.theme.DmOnlyIcons
import com.dmonly.app.ui.theme.DmOnlyTheme

@Composable
fun UpdateCard(
    currentVersion: String,
    savedRepo: String,
    feedbackMessage: String?,
    onSaveRepo: (String) -> Boolean,
    onOpenReleases: (String) -> Unit,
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
                text = "Opens GitHub Releases in your browser so DMBox keeps zero internet permission.",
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
                            text = "owner/DMBox",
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
                                onOpenReleases(repoDraft)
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

            NeoButton(
                text = "Open GitHub Releases",
                icon = DmOnlyIcons.ExternalLink,
                backgroundColor = colors.accentViolet,
                contentColor = colors.inkOnViolet,
                onClick = {
                    if (saveAndValidate()) onOpenReleases(repoDraft)
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (!feedbackMessage.isNullOrBlank()) {
                BasicText(
                    text = feedbackMessage,
                    style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.accentBrandCoral)
                )
            } else {
                BasicText(
                    text = "Zero INTERNET • zero background checks.",
                    style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary)
                )
            }
        }
    }
}
