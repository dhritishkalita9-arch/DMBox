package com.dmonly.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.dmonly.app.data.DigestFilter
import com.dmonly.app.data.MessageCategory
import com.dmonly.app.data.QuarantineItem
import com.dmonly.app.data.groupQuarantineBySender
import com.dmonly.app.ui.components.NeoBadgePill
import com.dmonly.app.ui.components.NeoButton
import com.dmonly.app.ui.components.NeoCard
import com.dmonly.app.ui.components.SwipeableDigestCard
import com.dmonly.app.ui.components.rememberHapticController
import com.dmonly.app.ui.theme.DmOnlyGeometry
import com.dmonly.app.ui.theme.DmOnlyIcons
import com.dmonly.app.ui.theme.DmOnlyTheme
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
private val DATE_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d HH:mm", Locale.US)

@Composable
fun DigestScreen(
    items: List<QuarantineItem>,
    lastDismissed: QuarantineItem?,
    onDismissItem: (Long) -> Unit,
    onUndoDismiss: () -> Unit,
    onExpireUndo: () -> Unit,
    onClearAll: () -> Unit,
    onOpenInstagram: () -> Unit,
    onSendTestReel: () -> Unit,
    feedbackMessage: String?
) {
    val colors = DmOnlyTheme.colors
    val haptics = rememberHapticController()

    var selectedFilter by remember { mutableStateOf(DigestFilter.ALL) }
    val filteredItems = remember(items, selectedFilter) {
        when (selectedFilter) {
            DigestFilter.ALL -> items
            DigestFilter.REELS -> items.filter { it.category == MessageCategory.REEL }
            DigestFilter.POSTS -> items.filter { it.category == MessageCategory.SHARED_POST }
            DigestFilter.REACTIONS -> items.filter { it.category == MessageCategory.REACTION }
        }
    }
    val groups = remember(filteredItems) { groupQuarantineBySender(filteredItems) }

    var confirmClear by remember { mutableStateOf(false) }
    LaunchedEffect(confirmClear) {
        if (confirmClear) {
            delay(3_500L)
            confirmClear = false
        }
    }

    LaunchedEffect(lastDismissed?.id) {
        if (lastDismissed != null) {
            delay(4_000L)
            onExpireUndo()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = if (lastDismissed != null) 78.dp else 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "digest_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = "Inbox",
                            style = DmOnlyTheme.typography.displayHero.copy(color = colors.ink)
                        )
                        BasicText(
                            text = "Silenced items • auto-clears in 7 days",
                            style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeoButton(
                            text = "Open IG",
                            icon = DmOnlyIcons.ExternalLink,
                            backgroundColor = colors.accentLime,
                            onClick = onOpenInstagram,
                            modifier = Modifier.weight(1f)
                        )
                        NeoButton(
                            text = if (confirmClear) "Tap again" else "Clear all",
                            icon = DmOnlyIcons.Trash,
                            backgroundColor = if (confirmClear) colors.accentCoral else colors.surface,
                            contentColor = if (confirmClear) colors.inkOnAccent else colors.ink,
                            enabled = items.isNotEmpty(),
                            hapticOnPress = false,
                            onClick = {
                                if (confirmClear) {
                                    haptics.reject()
                                    confirmClear = false
                                    onClearAll()
                                } else {
                                    haptics.tick()
                                    confirmClear = true
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Filter pill strip
                    if (items.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DigestFilter.entries.forEach { filter ->
                                val active = selectedFilter == filter
                                NeoBadgePill(
                                    text = filter.label,
                                    backgroundColor = if (active) colors.accentViolet else colors.surface,
                                    contentColor = if (active) colors.inkOnViolet else colors.ink,
                                    onClick = {
                                        if (!active) {
                                            haptics.tick()
                                            selectedFilter = filter
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (!feedbackMessage.isNullOrBlank()) {
                        NeoBadgePill(
                            text = feedbackMessage,
                            backgroundColor = colors.accentAmber
                        )
                    }
                }
            }

            if (groups.isEmpty()) {
                item(key = "empty_state") {
                    NeoCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        backgroundColor = colors.surface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(DmOnlyGeometry.CardShape)
                                    .background(colors.accentLime, DmOnlyGeometry.CardShape)
                                    .border(DmOnlyGeometry.BorderWidth, colors.border, DmOnlyGeometry.CardShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    imageVector = DmOnlyIcons.Inbox,
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(colors.inkOnAccent),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            BasicText(
                                text = if (selectedFilter == DigestFilter.ALL) "Inbox is clean" else "None here",
                                style = DmOnlyTheme.typography.displayTitle.copy(color = colors.ink)
                            )
                            BasicText(
                                text = "Silenced reels, posts, and reactions pile up here so you can check them on your schedule.",
                                style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkSecondary)
                            )
                            if (selectedFilter == DigestFilter.ALL) {
                                Spacer(Modifier.height(2.dp))
                                NeoButton(
                                    text = "Send test reel",
                                    icon = DmOnlyIcons.Play,
                                    backgroundColor = colors.accentAmber,
                                    onClick = onSendTestReel
                                )
                            }
                        }
                    }
                }
            } else {
                groups.forEach { group ->
                    item(key = "group_${group.senderName}") {
                        val avatarColor = remember(group.senderName, colors.isDark) {
                            val options = listOf(
                                colors.accentLavender,
                                colors.accentAmber,
                                colors.accentBrandCoral,
                                colors.accentLime
                            )
                            options[(group.senderName.hashCode() and 0x7FFFFFFF) % options.size]
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(DmOnlyGeometry.BadgeShape)
                                        .background(avatarColor, DmOnlyGeometry.BadgeShape)
                                        .border(1.5.dp, colors.border, DmOnlyGeometry.BadgeShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        text = group.senderName.firstOrNull()?.toString() ?: "?",
                                        style = DmOnlyTheme.typography.monoBadge.copy(color = colors.inkOnAccent)
                                    )
                                }
                                BasicText(
                                    text = "${group.senderName} • ${group.headerSummary}",
                                    style = DmOnlyTheme.typography.sectionHeader.copy(color = colors.ink)
                                )
                            }
                            NeoBadgePill(
                                text = formatTimestamp(group.latestTimestampMs),
                                backgroundColor = colors.surfaceAlt,
                                contentColor = colors.ink
                            )
                        }
                    }

                    items(
                        items = group.items,
                        key = { it.id }
                    ) { entry ->
                        SwipeableDigestCard(
                            item = entry,
                            timestampLabel = formatTimestamp(entry.timestampMs),
                            onDismiss = { onDismissItem(entry.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        // Animated forgiving Undo toast bar
        AnimatedVisibility(
            visible = lastDismissed != null,
            enter = slideInVertically(tween(190)) { it } + fadeIn(tween(140)),
            exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(110)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DmOnlyGeometry.ButtonShape)
                    .background(colors.ink, DmOnlyGeometry.ButtonShape)
                    .border(DmOnlyGeometry.BorderWidth, colors.border, DmOnlyGeometry.ButtonShape)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BasicText(
                    text = "Removed ${lastDismissed?.category?.label?.lowercase(Locale.US) ?: "item"}",
                    style = DmOnlyTheme.typography.bodySmall.copy(color = colors.canvas),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Row(
                    modifier = Modifier
                        .clip(DmOnlyGeometry.BadgeShape)
                        .background(colors.accentLime, DmOnlyGeometry.BadgeShape)
                        .clickable(role = Role.Button) {
                            haptics.confirm()
                            onUndoDismiss()
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        imageVector = DmOnlyIcons.Undo,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.inkOnAccent),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    BasicText(
                        text = "Undo",
                        style = DmOnlyTheme.typography.monoBadge.copy(color = colors.inkOnAccent)
                    )
                }
            }
        }
    }
}

private fun formatTimestamp(timestampMs: Long): String {
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    return when {
        minutes < 1L -> "now"
        minutes < 60L -> "${minutes}m ago"
        minutes < 24L * 60L -> Instant.ofEpochMilli(timestampMs)
            .atZone(ZoneId.systemDefault())
            .format(TIME_FMT)
        else -> Instant.ofEpochMilli(timestampMs)
            .atZone(ZoneId.systemDefault())
            .format(DATE_TIME_FMT)
    }
}
