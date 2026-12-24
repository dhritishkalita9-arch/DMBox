package com.dmonly.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.dmonly.app.data.HealthState
import com.dmonly.app.ui.components.NeoBadgePill
import com.dmonly.app.ui.components.NeoButton
import com.dmonly.app.ui.components.NeoCard
import com.dmonly.app.ui.components.rememberHapticController
import com.dmonly.app.ui.theme.DmOnlyGeometry
import com.dmonly.app.ui.theme.DmOnlyIcons
import com.dmonly.app.ui.theme.DmOnlyTheme

/**
 * Calm one-step-at-a-time setup wizard.
 * Auto-advances when a system permission flips to granted so setup feels effortless.
 */
@Composable
fun OnboardingScreen(
    health: HealthState,
    feedbackMessage: String?,
    onOpenListenerSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenIgNotificationSettings: () -> Unit,
    onToggleIgSilencedConfirmed: (Boolean) -> Unit,
    onRequestPostNotifications: () -> Unit,
    onFinish: () -> Unit
) {
    val colors = DmOnlyTheme.colors
    val haptics = rememberHapticController()

    val needsPostNotif = !health.postNotificationsGranted
    val totalSteps = if (needsPostNotif) 4 else 3

    // Start on the first incomplete step so returning users never repeat done steps.
    var currentStep by remember {
        mutableIntStateOf(
            when {
                !health.listenerGranted -> 0
                !health.batteryUnrestricted -> 1
                !health.isIgSilencedHealthy -> 2
                needsPostNotif -> 3
                else -> 2
            }
        )
    }

    // Auto-advance cleanly the moment a permission is granted in Android Settings.
    LaunchedEffect(health.listenerGranted, health.batteryUnrestricted) {
        if (currentStep == 0 && health.listenerGranted) {
            haptics.confirm()
            currentStep = if (!health.batteryUnrestricted) 1 else 2
        } else if (currentStep == 1 && health.batteryUnrestricted) {
            haptics.confirm()
            currentStep = 2
        }
    }

    val safeStep = currentStep.coerceIn(0, totalSteps - 1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal top header: brand + step count + Skip
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "DMbox",
                    style = DmOnlyTheme.typography.displayTitle.copy(color = colors.ink)
                )
                BasicText(
                    text = "Skip",
                    style = DmOnlyTheme.typography.monoBadge.copy(color = colors.inkSecondary),
                    modifier = Modifier
                        .clip(DmOnlyGeometry.BadgeShape)
                        .clickable(role = Role.Button) {
                            haptics.tick()
                            onFinish()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Clean segmented progress indicator (tappable to review any step)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(totalSteps) { idx ->
                    val done = when (idx) {
                        0 -> health.listenerGranted
                        1 -> health.batteryUnrestricted
                        2 -> health.isIgSilencedHealthy
                        else -> health.postNotificationsGranted
                    }
                    val active = idx == safeStep
                    val barColor = when {
                        done -> colors.accentLime
                        active -> colors.accentViolet
                        else -> colors.surfaceAlt
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(DmOnlyGeometry.BadgeShape)
                            .background(barColor, DmOnlyGeometry.BadgeShape)
                            .border(1.5.dp, colors.border, DmOnlyGeometry.BadgeShape)
                            .clickable(role = Role.Button) {
                                haptics.tick()
                                currentStep = idx
                            }
                    )
                }
            }
        }

        // ONE clear, calm focused card for the current step
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (safeStep) {
                0 -> StepCardLayout(
                    stepTag = "Step 1 of $totalSteps",
                    isDone = health.listenerGranted,
                    title = "Turn on access",
                    body = "On the next screen, find DMbox Firewall and switch it ON so it can silence Instagram reels.",
                    note = "100% offline. Nothing ever leaves your phone.",
                    primaryText = if (health.listenerGranted) "Next step" else "Open settings",
                    primaryBg = colors.accentLime,
                    onPrimary = {
                        if (health.listenerGranted) {
                            haptics.tick()
                            currentStep = 1
                        } else {
                            onOpenListenerSettings()
                        }
                    }
                )

                1 -> StepCardLayout(
                    stepTag = "Step 2 of $totalSteps",
                    isDone = health.batteryUnrestricted,
                    title = "Keep it active",
                    body = "Set battery usage for DMbox to Unrestricted so Android doesn't put it to sleep.",
                    note = "Event-driven only — uses near-zero battery.",
                    primaryText = if (health.batteryUnrestricted) "Next step" else "Open battery",
                    primaryBg = colors.accentLime,
                    onPrimary = {
                        if (health.batteryUnrestricted) {
                            haptics.tick()
                            currentStep = 2
                        } else {
                            onOpenBatterySettings()
                        }
                    }
                )

                2 -> NeoCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.surface
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeoBadgePill(
                                text = "Step 3 of $totalSteps",
                                backgroundColor = colors.accentLavender
                            )
                            if (health.isIgSilencedHealthy) {
                                NeoBadgePill(
                                    text = "Done",
                                    icon = DmOnlyIcons.Check,
                                    backgroundColor = colors.accentLime
                                )
                            }
                        }

                        BasicText(
                            text = "Mute Instagram",
                            style = DmOnlyTheme.typography.displayHero.copy(color = colors.ink)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SimpleInstructionLine("1", "Tap Open IG settings below")
                            SimpleInstructionLine("2", "Tap Direct / Messages → pick Silent")
                            SimpleInstructionLine("3", "Leave the toggle ON (don't turn off)")
                        }

                        if (health.igChannelObservedLoud) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(DmOnlyGeometry.ButtonShape)
                                    .background(colors.accentAmber, DmOnlyGeometry.ButtonShape)
                                    .border(1.5.dp, colors.border, DmOnlyGeometry.ButtonShape)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                BasicText(
                                    text = "Last IG alert still made sound. Set it to Silent.",
                                    style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkOnAccent)
                                )
                            }
                        }

                        Spacer(Modifier.height(2.dp))

                        NeoButton(
                            text = if (health.igInstalled) "Open IG settings" else "IG not installed",
                            icon = DmOnlyIcons.ExternalLink,
                            backgroundColor = colors.accentAmber,
                            enabled = health.igInstalled,
                            onClick = onOpenIgNotificationSettings,
                            modifier = Modifier.fillMaxWidth()
                        )

                        NeoButton(
                            text = if (needsPostNotif) "I set it to Silent →" else "I'm done — Open DMbox",
                            icon = DmOnlyIcons.Check,
                            backgroundColor = colors.accentLime,
                            onClick = {
                                haptics.confirm()
                                onToggleIgSilencedConfirmed(true)
                                if (needsPostNotif) {
                                    currentStep = 3
                                } else {
                                    onFinish()
                                }
                            },
                            hapticOnPress = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                else -> StepCardLayout(
                    stepTag = "Step 4 of $totalSteps",
                    isDone = health.postNotificationsGranted,
                    title = "Allow alerts",
                    body = "Let DMbox send notifications so real DMs pop up with sound and Quick Reply.",
                    note = "Only real messages, calls, mentions & VIPs buzz.",
                    primaryText = if (health.postNotificationsGranted) "Open DMbox" else "Allow alerts",
                    primaryBg = colors.accentLime,
                    onPrimary = {
                        if (health.postNotificationsGranted) {
                            haptics.confirm()
                            onFinish()
                        } else {
                            onRequestPostNotifications()
                        }
                    }
                )
            }

            if (!feedbackMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DmOnlyGeometry.ButtonShape)
                        .background(colors.accentCoral, DmOnlyGeometry.ButtonShape)
                        .border(1.5.dp, colors.border, DmOnlyGeometry.ButtonShape)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    BasicText(
                        text = feedbackMessage,
                        style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkOnAccent)
                    )
                }
            }
        }

        // Calm bottom nav: Back / Done
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (safeStep > 0) {
                NeoButton(
                    text = "Back",
                    backgroundColor = colors.surface,
                    contentColor = colors.ink,
                    onClick = {
                        haptics.tick()
                        currentStep = (safeStep - 1).coerceAtLeast(0)
                    }
                )
            } else {
                Spacer(Modifier.height(44.dp))
            }

            if (safeStep < totalSteps - 1 && (safeStep != 2 || health.isIgSilencedHealthy)) {
                NeoButton(
                    text = "Next",
                    icon = DmOnlyIcons.ArrowRight,
                    backgroundColor = colors.surface,
                    contentColor = colors.ink,
                    onClick = {
                        haptics.tick()
                        currentStep = (safeStep + 1).coerceAtMost(totalSteps - 1)
                    }
                )
            } else if (safeStep == totalSteps - 1) {
                NeoButton(
                    text = "Finish",
                    icon = DmOnlyIcons.Check,
                    backgroundColor = colors.accentViolet,
                    contentColor = colors.inkOnViolet,
                    onClick = {
                        haptics.confirm()
                        onFinish()
                    },
                    hapticOnPress = false
                )
            } else {
                Spacer(Modifier.height(44.dp))
            }
        }
    }
}

@Composable
private fun StepCardLayout(
    stepTag: String,
    isDone: Boolean,
    title: String,
    body: String,
    note: String,
    primaryText: String,
    primaryBg: androidx.compose.ui.graphics.Color,
    onPrimary: () -> Unit
) {
    val colors = DmOnlyTheme.colors
    NeoCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = colors.surface
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeoBadgePill(
                    text = stepTag,
                    backgroundColor = colors.accentLavender
                )
                if (isDone) {
                    NeoBadgePill(
                        text = "Done",
                        icon = DmOnlyIcons.Check,
                        backgroundColor = colors.accentLime
                    )
                }
            }

            BasicText(
                text = title,
                style = DmOnlyTheme.typography.displayHero.copy(color = colors.ink)
            )
            BasicText(
                text = body,
                style = DmOnlyTheme.typography.body.copy(color = colors.ink)
            )
            BasicText(
                text = note,
                style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary)
            )

            Spacer(Modifier.height(4.dp))

            NeoButton(
                text = primaryText,
                icon = if (isDone) DmOnlyIcons.ArrowRight else DmOnlyIcons.ExternalLink,
                backgroundColor = primaryBg,
                shadowOffset = DmOnlyGeometry.ShadowOffset,
                onClick = onPrimary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SimpleInstructionLine(number: String, text: String) {
    val colors = DmOnlyTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(DmOnlyGeometry.BadgeShape)
                .background(colors.surfaceAlt, DmOnlyGeometry.BadgeShape)
                .border(1.5.dp, colors.border, DmOnlyGeometry.BadgeShape),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = number,
                style = DmOnlyTheme.typography.monoBadge.copy(color = colors.ink)
            )
        }
        BasicText(
            text = text,
            style = DmOnlyTheme.typography.bodySmall.copy(color = colors.ink)
        )
    }
}
