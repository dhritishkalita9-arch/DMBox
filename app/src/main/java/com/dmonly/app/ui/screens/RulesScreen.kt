package com.dmonly.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.dmonly.app.data.FilterRules
import com.dmonly.app.data.RulePreset
import com.dmonly.app.engine.GitHubRelease
import com.dmonly.app.ui.components.ChunkySwitch
import com.dmonly.app.ui.components.NeoBadgePill
import com.dmonly.app.ui.components.NeoCard
import com.dmonly.app.ui.components.NeoChip
import com.dmonly.app.ui.components.NeoInputRow
import com.dmonly.app.ui.components.StaggeredEntrance
import com.dmonly.app.ui.components.UpdateCard
import com.dmonly.app.ui.components.UpdateUiState
import com.dmonly.app.ui.components.neoBrutalistClickable
import com.dmonly.app.ui.components.rememberHapticController
import java.io.File
import com.dmonly.app.ui.theme.DmOnlyGeometry
import com.dmonly.app.ui.theme.DmOnlyIcons
import com.dmonly.app.ui.theme.DmOnlyMotion
import com.dmonly.app.ui.theme.DmOnlyTheme
import com.dmonly.app.ui.theme.LocalReducedMotion

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesScreen(
    rules: FilterRules,
    hapticsEnabled: Boolean,
    currentVersion: String,
    githubRepo: String,
    updateUiState: UpdateUiState,
    onApplyPreset: (RulePreset) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSaveGithubRepo: (String) -> Boolean,
    onCheckUpdates: (String) -> Unit,
    onDownloadUpdate: (GitHubRelease) -> Unit,
    onInstallUpdate: (GitHubRelease, File) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onOpenReleasePage: (String) -> Unit,
    onUpdateRules: ((FilterRules) -> FilterRules) -> Unit,
    onAddVip: (String) -> Boolean,
    onRemoveVip: (String) -> Unit,
    onAddAllowKeyword: (String) -> Boolean,
    onRemoveAllowKeyword: (String) -> Unit,
    onAddQuarantineKeyword: (String) -> Boolean,
    onRemoveQuarantineKeyword: (String) -> Unit
) {
    val colors = DmOnlyTheme.colors
    val haptics = rememberHapticController()

    var vipExpanded by remember { mutableStateOf(true) }
    var allowExpanded by remember { mutableStateOf(true) }
    var blockExpanded by remember { mutableStateOf(true) }

    var vipDraft by remember { mutableStateOf("") }
    var vipError by remember { mutableStateOf<String?>(null) }

    var allowKeywordDraft by remember { mutableStateOf("") }
    var allowKeywordError by remember { mutableStateOf<String?>(null) }

    var quarantineKeywordDraft by remember { mutableStateOf("") }
    var quarantineKeywordError by remember { mutableStateOf<String?>(null) }

    val activePreset = remember(rules) { detectActivePreset(rules) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        run {
            StaggeredEntrance(index = 0) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = "Rules",
                            style = DmOnlyTheme.typography.displayHero.copy(color = colors.ink)
                        )
                        BasicText(
                            text = "VIP > Keep loud > Mute > Drop > DM",
                            style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary)
                        )
                    }

                    // 1-tap friendly presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RulePreset.entries.forEach { preset ->
                            val isSelected = activePreset == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .neoBrutalistClickable(
                                        shadowOffset = DmOnlyGeometry.SmallShadowOffset,
                                        cornerRadius = DmOnlyGeometry.ButtonRadius,
                                        backgroundColor = if (isSelected) colors.accentViolet else colors.surface,
                                        borderColor = colors.border,
                                        shadowColor = colors.shadow,
                                        hapticOnPress = false,
                                        onClick = {
                                            haptics.presetTap()
                                            onApplyPreset(preset)
                                        }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = preset.label,
                                    style = DmOnlyTheme.typography.monoBadge.copy(
                                        color = if (isSelected) colors.inkOnViolet else colors.ink
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // VIP People
        run {
            StaggeredEntrance(index = 1) {
                CollapsibleRuleCard(
                    title = "VIP people",
                    badgeText = "${rules.vipContacts.size}",
                    badgeColor = colors.accentLavender,
                    expanded = vipExpanded,
                    onToggleExpand = {
                        haptics.tick()
                        vipExpanded = !vipExpanded
                    }
                ) {
                    BasicText(
                        text = "Always alert immediately, even if they spam reels.",
                        style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkSecondary)
                    )
                    NeoInputRow(
                        value = vipDraft,
                        onValueChange = {
                            vipDraft = it
                            vipError = null
                        },
                        placeholder = "Mom, Maya, Rohan...",
                        buttonColor = colors.accentLavender,
                        onAdd = {
                            if (onAddVip(vipDraft)) {
                                haptics.confirm()
                                vipDraft = ""
                                vipError = null
                            } else {
                                haptics.reject()
                                vipError = if (vipDraft.isBlank()) "Type a name first" else "Already starred"
                            }
                        }
                    )
                    if (vipError != null) {
                        BasicText(
                            text = vipError.orEmpty(),
                            style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.accentBrandCoral)
                        )
                    }
                    if (rules.vipContacts.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rules.vipContacts.sorted().forEach { vip ->
                                NeoChip(
                                    label = "★ $vip",
                                    backgroundColor = colors.accentLavender,
                                    onRemove = { onRemoveVip(vip) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Keep Loud (Allowlist)
        run {
            StaggeredEntrance(index = 2) {
                CollapsibleRuleCard(
                    title = "Keep loud",
                    badgeText = "Allow",
                    badgeColor = colors.accentLime,
                    expanded = allowExpanded,
                    onToggleExpand = {
                        haptics.tick()
                        allowExpanded = !allowExpanded
                    }
                ) {
                    RuleToggleRow(
                        label = "Photos & videos",
                        description = "e.g. \"Sent a photo\"",
                        checked = rules.allowMedia,
                        activeColor = colors.accentLime,
                        onCheckedChange = { checked -> onUpdateRules { it.copy(allowMedia = checked) } }
                    )
                    RuleToggleRow(
                        label = "Mentions & tags",
                        description = "e.g. \"mentioned you\"",
                        checked = rules.allowMentions,
                        activeColor = colors.accentLime,
                        onCheckedChange = { checked -> onUpdateRules { it.copy(allowMentions = checked) } }
                    )
                    RuleToggleRow(
                        label = "Voice notes",
                        description = "e.g. \"Sent a voice message\"",
                        checked = rules.allowVoiceNotes,
                        activeColor = colors.accentLime,
                        onCheckedChange = { checked -> onUpdateRules { it.copy(allowVoiceNotes = checked) } }
                    )
                    RuleToggleRow(
                        label = "Calls",
                        description = "Video & audio calls",
                        checked = rules.allowCalls,
                        activeColor = colors.accentLime,
                        onCheckedChange = { checked -> onUpdateRules { it.copy(allowCalls = checked) } }
                    )

                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = "Urgent words (regex OK)",
                        style = DmOnlyTheme.typography.monoBadge.copy(color = colors.inkSecondary)
                    )
                    NeoInputRow(
                        value = allowKeywordDraft,
                        onValueChange = {
                            allowKeywordDraft = it
                            allowKeywordError = null
                        },
                        placeholder = "urgent, exam, otp...",
                        buttonColor = colors.accentLime,
                        onAdd = {
                            if (onAddAllowKeyword(allowKeywordDraft)) {
                                haptics.confirm()
                                allowKeywordDraft = ""
                                allowKeywordError = null
                            } else {
                                haptics.reject()
                                allowKeywordError = if (allowKeywordDraft.isBlank()) {
                                    "Type a word first"
                                } else {
                                    "Already added"
                                }
                            }
                        }
                    )
                    if (allowKeywordError != null) {
                        BasicText(
                            text = allowKeywordError.orEmpty(),
                            style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.accentBrandCoral)
                        )
                    }
                    if (rules.allowKeywords.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rules.allowKeywords.forEach { kw ->
                                NeoChip(
                                    label = kw,
                                    backgroundColor = colors.accentLime,
                                    onRemove = { onRemoveAllowKeyword(kw) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Mute & Drop
        run {
            StaggeredEntrance(index = 3) {
                CollapsibleRuleCard(
                    title = "Mute & drop",
                    badgeText = "Quiet",
                    badgeColor = colors.accentAmber,
                    expanded = blockExpanded,
                    onToggleExpand = {
                        haptics.tick()
                        blockExpanded = !blockExpanded
                    }
                ) {
                    RuleToggleRow(
                        label = "Reels",
                        description = "Save to Inbox silently",
                        checked = rules.quarantineReels,
                        activeColor = colors.accentBrandCoral,
                        onCheckedChange = { checked -> onUpdateRules { it.copy(quarantineReels = checked) } }
                    )
                    RuleToggleRow(
                        label = "Shared posts",
                        description = "Forwarded posts & links",
                        checked = rules.quarantinePosts,
                        activeColor = colors.accentLavender,
                        onCheckedChange = { checked -> onUpdateRules { it.copy(quarantinePosts = checked) } }
                    )
                    RuleToggleRow(
                        label = "Reactions",
                        description = "Likes & emoji reacts",
                        checked = rules.quarantineReactions,
                        activeColor = colors.accentAmber,
                        onCheckedChange = { checked -> onUpdateRules { it.copy(quarantineReactions = checked) } }
                    )
                    RuleToggleRow(
                        label = "Social spam",
                        description = "Drop likes, follows & live",
                        checked = rules.blockSocialNoise,
                        activeColor = colors.accentCoral,
                        onCheckedChange = { checked -> onUpdateRules { it.copy(blockSocialNoise = checked) } }
                    )

                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = "Mute words (regex OK)",
                        style = DmOnlyTheme.typography.monoBadge.copy(color = colors.inkSecondary)
                    )
                    NeoInputRow(
                        value = quarantineKeywordDraft,
                        onValueChange = {
                            quarantineKeywordDraft = it
                            quarantineKeywordError = null
                        },
                        placeholder = "giveaway, promo...",
                        buttonColor = colors.accentAmber,
                        onAdd = {
                            if (onAddQuarantineKeyword(quarantineKeywordDraft)) {
                                haptics.confirm()
                                quarantineKeywordDraft = ""
                                quarantineKeywordError = null
                            } else {
                                haptics.reject()
                                quarantineKeywordError = if (quarantineKeywordDraft.isBlank()) {
                                    "Type a word first"
                                } else {
                                    "Already added"
                                }
                            }
                        }
                    )
                    if (quarantineKeywordError != null) {
                        BasicText(
                            text = quarantineKeywordError.orEmpty(),
                            style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.accentBrandCoral)
                        )
                    }
                    if (rules.quarantineKeywords.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rules.quarantineKeywords.forEach { kw ->
                                NeoChip(
                                    label = kw,
                                    backgroundColor = colors.accentAmber,
                                    onRemove = { onRemoveQuarantineKeyword(kw) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tactile & Battery card
        run {
            NeoCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = colors.surfaceAlt,
                shadowOffset = DmOnlyGeometry.SmallShadowOffset
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp)
                            .clickable(role = Role.Switch) {
                                val next = !hapticsEnabled
                                onToggleHaptics(next)
                                if (next) haptics.confirm()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                imageVector = DmOnlyIcons.Haptics,
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(colors.ink),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                BasicText(
                                    text = "Tactile haptics",
                                    style = DmOnlyTheme.typography.body.copy(color = colors.ink)
                                )
                                BasicText(
                                    text = "Crisp mechanical clicks",
                                    style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkSecondary)
                                )
                            }
                        }
                        ChunkySwitch(
                            checked = hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            activeColor = colors.accentViolet
                        )
                    }

                    BasicText(
                        text = "Battery saver: event-driven listener, zero polling, batched SQLite writes.",
                        style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary)
                    )
                }
            }
        }

        UpdateCard(
            currentVersion = currentVersion,
            savedRepo = githubRepo,
            uiState = updateUiState,
            onSaveRepo = onSaveGithubRepo,
            onCheckUpdates = onCheckUpdates,
            onDownloadUpdate = onDownloadUpdate,
            onInstallUpdate = onInstallUpdate,
            onOpenInstallPermission = onOpenInstallPermission,
            onOpenReleasePage = onOpenReleasePage
        )

        Spacer(Modifier.height(6.dp))
    }
}

private fun detectActivePreset(rules: FilterRules): RulePreset? {
    return when {
        rules.allowMedia && rules.allowVoiceNotes && rules.allowMentions && rules.allowCalls &&
            rules.quarantineReels && rules.quarantinePosts && rules.quarantineReactions && rules.blockSocialNoise ->
            RulePreset.BALANCED
        !rules.allowMedia && !rules.allowVoiceNotes && !rules.allowMentions && rules.allowCalls &&
            rules.quarantineReels && rules.quarantinePosts && rules.quarantineReactions && rules.blockSocialNoise ->
            RulePreset.STRICT
        rules.allowMedia && rules.allowVoiceNotes && rules.allowMentions && rules.allowCalls &&
            rules.quarantineReels && !rules.quarantinePosts && !rules.quarantineReactions && rules.blockSocialNoise ->
            RulePreset.MINIMAL
        else -> null
    }
}

@Composable
private fun CollapsibleRuleCard(
    title: String,
    badgeText: String,
    badgeColor: Color,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = DmOnlyTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 180),
        label = "chevronRotation"
    )

    NeoCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = colors.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onToggleExpand)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BasicText(
                        text = title,
                        style = DmOnlyTheme.typography.cardTitle.copy(color = colors.ink)
                    )
                    NeoBadgePill(
                        text = badgeText,
                        backgroundColor = badgeColor
                    )
                }
                Image(
                    imageVector = DmOnlyIcons.ChevronDown,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    colorFilter = ColorFilter.tint(colors.ink),
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(rotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (reducedMotion) {
                    fadeIn(tween(100))
                } else {
                    expandVertically(DmOnlyMotion.ExpandSpring) + fadeIn(tween(150))
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(80))
                } else {
                    shrinkVertically(DmOnlyMotion.ExpandSpring) + fadeOut(tween(110))
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(colors.border)
                    )
                    content()
                }
            }
        }
    }
}

@Composable
private fun RuleToggleRow(
    label: String,
    description: String,
    checked: Boolean,
    activeColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = DmOnlyTheme.colors
    val haptics = rememberHapticController()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Switch) {
                val next = !checked
                haptics.toggle(next)
                onCheckedChange(next)
            }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            BasicText(
                text = label,
                style = DmOnlyTheme.typography.body.copy(color = colors.ink)
            )
            BasicText(
                text = description,
                style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkSecondary)
            )
        }
        ChunkySwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeColor = activeColor
        )
    }
}
