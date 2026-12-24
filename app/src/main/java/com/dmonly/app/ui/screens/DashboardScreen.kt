package com.dmonly.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.dmonly.app.R
import com.dmonly.app.data.DailyStats
import com.dmonly.app.data.HealthState
import com.dmonly.app.data.ThemeMode
import com.dmonly.app.engine.TestScenario
import com.dmonly.app.ui.components.AnimatedNoiseBar
import com.dmonly.app.ui.components.ChunkySwitch
import com.dmonly.app.ui.components.NeoBadgePill
import com.dmonly.app.ui.components.NeoButton
import com.dmonly.app.ui.components.NeoCard
import com.dmonly.app.ui.components.RollingCounter
import com.dmonly.app.ui.components.StaggeredEntrance
import com.dmonly.app.ui.components.neoBrutalistClickable
import com.dmonly.app.ui.components.rememberHapticController
import com.dmonly.app.ui.theme.DmOnlyGeometry
import com.dmonly.app.ui.theme.DmOnlyIcons
import com.dmonly.app.ui.theme.DmOnlyMotion
import com.dmonly.app.ui.theme.DmOnlyTheme
import com.dmonly.app.ui.theme.LocalReducedMotion

@Composable
fun DashboardScreen(
    firewallEnabled: Boolean,
    stats: DailyStats,
    health: HealthState,
    themeMode: ThemeMode,
    hapticsEnabled: Boolean,
    testFeedback: String?,
    testShowInboxLink: Boolean,
    onToggleFirewall: (Boolean) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleHaptics: () -> Unit,
    onFixListener: () -> Unit,
    onFixBattery: () -> Unit,
    onFixIgSilenced: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onOpenSetupGuide: () -> Unit,
    onSendTest: (TestScenario) -> Unit,
    onOpenInbox: () -> Unit
) {
    val colors = DmOnlyTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val haptics = rememberHapticController()

    val killSwitchBg by animateColorAsState(
        targetValue = if (firewallEnabled) colors.accentLime else colors.mutedOff,
        animationSpec = tween(if (reducedMotion) 0 else 210),
        label = "killSwitchBg"
    )
    val killSwitchFg = if (firewallEnabled) colors.inkOnAccent else colors.ink

    // Finite one-shot punch scale when arming/disarming (zero idle GPU drain!)
    val shieldPunch = remember { Animatable(1f) }
    LaunchedEffect(firewallEnabled, reducedMotion) {
        if (!reducedMotion) {
            shieldPunch.snapTo(0.84f)
            shieldPunch.animateTo(1f, DmOnlyMotion.PunchSpringFloat)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        // Header with actual DMbox A3 icon emblem + Haptics & Theme toggles
        run {
            StaggeredEntrance(index = 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(DmOnlyGeometry.ButtonShape)
                                .background(Color.White, DmOnlyGeometry.ButtonShape)
                                .border(DmOnlyGeometry.BorderWidth, colors.border, DmOnlyGeometry.ButtonShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_dmbox_mark),
                                contentDescription = "DMbox",
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Column {
                            BasicText(
                                text = "DMbox",
                                style = DmOnlyTheme.typography.displayTitle.copy(color = colors.ink)
                            )
                            BasicText(
                                text = "Local filter • manual updates",
                                style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .neoBrutalistClickable(
                                    shadowOffset = DmOnlyGeometry.SmallShadowOffset,
                                    cornerRadius = DmOnlyGeometry.ButtonRadius,
                                    backgroundColor = if (hapticsEnabled) colors.accentLavender else colors.surface,
                                    borderColor = colors.border,
                                    shadowColor = colors.shadow,
                                    onClick = onToggleHaptics
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                imageVector = DmOnlyIcons.Haptics,
                                contentDescription = if (hapticsEnabled) "Haptics on" else "Haptics off",
                                colorFilter = ColorFilter.tint(if (hapticsEnabled) colors.inkOnAccent else colors.inkSecondary),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .neoBrutalistClickable(
                                    shadowOffset = DmOnlyGeometry.SmallShadowOffset,
                                    cornerRadius = DmOnlyGeometry.ButtonRadius,
                                    backgroundColor = colors.surface,
                                    borderColor = colors.border,
                                    shadowColor = colors.shadow,
                                    onClick = onToggleTheme
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                imageVector = if (themeMode == ThemeMode.DARK) DmOnlyIcons.Sun else DmOnlyIcons.Moon,
                                contentDescription = "Toggle theme",
                                colorFilter = ColorFilter.tint(colors.ink),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }

        // Hero Master Firewall kill-switch card
        run {
            StaggeredEntrance(index = 1) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neoBrutalistClickable(
                            shadowOffset = DmOnlyGeometry.ShadowOffset,
                            cornerRadius = DmOnlyGeometry.CardRadius,
                            borderWidth = DmOnlyGeometry.BorderWidth,
                            backgroundColor = killSwitchBg,
                            borderColor = colors.border,
                            shadowColor = colors.shadow,
                            hapticOnPress = false,
                            onClick = {
                                val next = !firewallEnabled
                                haptics.toggle(next)
                                onToggleFirewall(next)
                            }
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeoBadgePill(
                                text = if (firewallEnabled) "Active" else "Paused",
                                icon = if (firewallEnabled) DmOnlyIcons.Shield else null,
                                backgroundColor = if (firewallEnabled) colors.inkOnAccent else colors.surface,
                                contentColor = if (firewallEnabled) colors.accentLime else colors.ink
                            )
                            ChunkySwitch(
                                checked = firewallEnabled,
                                onCheckedChange = onToggleFirewall,
                                activeColor = colors.surface,
                                inactiveColor = colors.surfaceAlt
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BasicText(
                                    text = if (firewallEnabled) "Quiet\nmode on" else "Filter\npaused",
                                    style = DmOnlyTheme.typography.displayHero.copy(color = killSwitchFg)
                                )
                                BasicText(
                                    text = if (firewallEnabled) {
                                        "Only real DMs buzz. Reels wait silently in Inbox."
                                    } else {
                                        "All Instagram alerts pass straight through."
                                    },
                                    style = DmOnlyTheme.typography.bodySmall.copy(
                                        color = if (firewallEnabled) colors.inkOnAccent else colors.inkSecondary
                                    )
                                )
                            }

                            Spacer(Modifier.width(10.dp))

                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .graphicsLayer {
                                        scaleX = shieldPunch.value
                                        scaleY = shieldPunch.value
                                    }
                                    .clip(DmOnlyGeometry.CardShape)
                                    .background(
                                        if (firewallEnabled) colors.surface else colors.surfaceAlt,
                                        DmOnlyGeometry.CardShape
                                    )
                                    .border(DmOnlyGeometry.BorderWidth, colors.border, DmOnlyGeometry.CardShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    imageVector = DmOnlyIcons.Shield,
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(
                                        if (firewallEnabled) colors.accentViolet else colors.inkSecondary
                                    ),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Calm adaptive Health Strip
        run {
            StaggeredEntrance(index = 2) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (health.allCoreStepsReady && health.postNotificationsGranted) {
                        // Compact calm strip when everything is healthy
                        NeoCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = colors.surface,
                            shadowOffset = DmOnlyGeometry.SmallShadowOffset
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(DmOnlyGeometry.BadgeShape)
                                            .background(colors.accentLime, DmOnlyGeometry.BadgeShape)
                                            .border(1.5.dp, colors.border, DmOnlyGeometry.BadgeShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            imageVector = DmOnlyIcons.Check,
                                            contentDescription = null,
                                            colorFilter = ColorFilter.tint(colors.inkOnAccent),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    BasicText(
                                        text = "All systems green • 3/3",
                                        style = DmOnlyTheme.typography.monoBadge.copy(color = colors.ink)
                                    )
                                }
                                NeoBadgePill(
                                    text = "Guide",
                                    backgroundColor = colors.surfaceAlt,
                                    contentColor = colors.ink,
                                    onClick = onOpenSetupGuide
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                text = "Setup health (${health.readyCount}/3)",
                                style = DmOnlyTheme.typography.sectionHeader.copy(color = colors.ink)
                            )
                            NeoBadgePill(
                                text = "Guide",
                                backgroundColor = colors.surface,
                                contentColor = colors.ink,
                                onClick = onOpenSetupGuide
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HealthPill(
                                label = "Access",
                                healthy = health.listenerGranted,
                                onClick = onFixListener,
                                modifier = Modifier.weight(1f)
                            )
                            HealthPill(
                                label = "Battery",
                                healthy = health.batteryUnrestricted,
                                onClick = onFixBattery,
                                modifier = Modifier.weight(1f)
                            )
                            HealthPill(
                                label = if (health.igChannelObservedLoud) "IG loud!" else "IG mute",
                                healthy = health.isIgSilencedHealthy,
                                onClick = onFixIgSilenced,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (!health.postNotificationsGranted) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .neoBrutalistClickable(
                                        shadowOffset = DmOnlyGeometry.SmallShadowOffset,
                                        backgroundColor = colors.accentCoral,
                                        borderColor = colors.border,
                                        shadowColor = colors.shadow,
                                        onClick = onRequestPostNotifications
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    BasicText(
                                        text = "Tap to allow DMbox alerts",
                                        style = DmOnlyTheme.typography.monoBadge.copy(color = colors.inkOnAccent)
                                    )
                                    Image(
                                        imageVector = DmOnlyIcons.Alert,
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(colors.inkOnAccent),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Today's Score grid + Noise Blocked bar
        run {
            StaggeredEntrance(index = 3) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BasicText(
                        text = "Today",
                        style = DmOnlyTheme.typography.sectionHeader.copy(color = colors.ink)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            badgeText = "Muted",
                            badgeColor = colors.accentAmber,
                            count = stats.quarantinedCount,
                            caption = "Reels & posts",
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            badgeText = "Alerted",
                            badgeColor = colors.accentLime,
                            count = stats.deliveredCount,
                            caption = "Real human DMs",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    NeoCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = colors.surface,
                        shadowOffset = DmOnlyGeometry.SmallShadowOffset
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText(
                                    text = "${stats.noiseBlockedPercent}% noise blocked",
                                    style = DmOnlyTheme.typography.monoBadge.copy(color = colors.ink)
                                )
                                BasicText(
                                    text = "${stats.droppedCount} spam dropped",
                                    style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary)
                                )
                            }
                            AnimatedNoiseBar(percent = stats.noiseBlockedPercent)
                        }
                    }
                }
            }
        }

        // Try it live simulator
        run {
            StaggeredEntrance(index = 4) {
                NeoCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.surface
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BasicText(
                                text = "Try it live",
                                style = DmOnlyTheme.typography.cardTitle.copy(color = colors.ink)
                            )
                            NeoBadgePill(
                                text = "Local test",
                                icon = DmOnlyIcons.Bolt,
                                backgroundColor = colors.accentLavender
                            )
                        }
                        BasicText(
                            text = "Test how DMbox splits a reel, a real DM, or a back-to-back burst right now.",
                            style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkSecondary)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeoButton(
                                text = "Reel",
                                icon = DmOnlyIcons.Play,
                                backgroundColor = colors.accentAmber,
                                onClick = { onSendTest(TestScenario.REEL) },
                                modifier = Modifier.weight(1f)
                            )
                            NeoButton(
                                text = "DM",
                                icon = DmOnlyIcons.Message,
                                backgroundColor = colors.accentLime,
                                onClick = { onSendTest(TestScenario.HUMAN_DM) },
                                modifier = Modifier.weight(1f)
                            )
                            NeoButton(
                                text = "Burst",
                                backgroundColor = colors.accentLavender,
                                onClick = { onSendTest(TestScenario.BURST) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        AnimatedVisibility(
                            visible = !testFeedback.isNullOrBlank(),
                            enter = expandVertically() + fadeIn(tween(140)),
                            exit = shrinkVertically() + fadeOut(tween(100))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(DmOnlyGeometry.ButtonShape)
                                    .background(colors.surfaceAlt, DmOnlyGeometry.ButtonShape)
                                    .border(1.5.dp, colors.border, DmOnlyGeometry.ButtonShape)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BasicText(
                                    text = testFeedback.orEmpty(),
                                    style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.ink),
                                    modifier = Modifier.weight(1f)
                                )
                                if (testShowInboxLink) {
                                    Spacer(Modifier.width(8.dp))
                                    NeoBadgePill(
                                        text = "Inbox →",
                                        backgroundColor = colors.accentBrandCoral,
                                        onClick = onOpenInbox
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun HealthPill(
    label: String,
    healthy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DmOnlyTheme.colors
    val bg = if (healthy) colors.accentLime else colors.accentCoral
    Box(
        modifier = modifier
            .neoBrutalistClickable(
                shadowOffset = DmOnlyGeometry.SmallShadowOffset,
                cornerRadius = 24.dp,
                backgroundColor = bg,
                borderColor = colors.border,
                shadowColor = colors.shadow,
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Image(
                imageVector = if (healthy) DmOnlyIcons.Check else DmOnlyIcons.Alert,
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.inkOnAccent),
                modifier = Modifier.size(11.dp)
            )
            Spacer(Modifier.width(4.dp))
            BasicText(
                text = label,
                style = DmOnlyTheme.typography.monoBadge.copy(color = colors.inkOnAccent),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatCard(
    badgeText: String,
    badgeColor: Color,
    count: Int,
    caption: String,
    modifier: Modifier = Modifier
) {
    val colors = DmOnlyTheme.colors
    NeoCard(
        modifier = modifier,
        backgroundColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NeoBadgePill(
                text = badgeText,
                backgroundColor = badgeColor
            )
            RollingCounter(
                count = count,
                color = colors.ink
            )
            BasicText(
                text = caption,
                style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkSecondary),
                maxLines = 1
            )
        }
    }
}
