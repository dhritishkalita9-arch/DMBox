package com.dmonly.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonly.app.data.MessageCategory
import com.dmonly.app.data.QuarantineItem
import com.dmonly.app.ui.theme.DmOnlyGeometry
import com.dmonly.app.ui.theme.DmOnlyIcons
import com.dmonly.app.ui.theme.DmOnlyMotion
import com.dmonly.app.ui.theme.DmOnlyTheme
import com.dmonly.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 1:1 GPU-layer gesture-tracked swipe-to-dismiss card with rubber-banding on the right edge,
 * momentum projection on flick, and velocity handoff into the settle spring.
 */
@Composable
fun SwipeableDigestCard(
    item: QuarantineItem,
    timestampLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DmOnlyTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val haptics = rememberHapticController()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val offsetX = remember(item.id) { Animatable(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(0f) }
    var crossedThreshold by remember(item.id) { mutableStateOf(false) }

    val thresholdPx = with(density) { 100.dp.toPx() }

    val badgeColor = when (item.category) {
        MessageCategory.REEL -> colors.accentBrandCoral
        MessageCategory.SHARED_POST -> colors.accentLavender
        MessageCategory.REACTION -> colors.accentAmber
        else -> colors.mutedOff
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { cardWidthPx = it.width.toFloat() }
    ) {
        // Revealed dismiss track underneath when swiping left
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = if (offsetX.value < -2f) 1f else 0f }
                .clip(DmOnlyGeometry.ButtonShape)
                .background(colors.accentCoral, DmOnlyGeometry.ButtonShape)
                .border(DmOnlyGeometry.BorderWidth, colors.border, DmOnlyGeometry.ButtonShape)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = if (crossedThreshold) "Release" else "Dismiss",
                    style = DmOnlyTheme.typography.monoBadge.copy(color = colors.inkOnAccent)
                )
                Spacer(Modifier.width(6.dp))
                Image(
                    imageVector = DmOnlyIcons.Trash,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.inkOnAccent),
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // Foreground draggable card moved purely on GPU graphicsLayer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = offsetX.value }
                .pointerInput(item.id) {
                    val velocityTracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = {
                            velocityTracker.resetTracking()
                            haptics.swipeStart()
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val candidate = offsetX.value + dragAmount
                            val clamped = if (candidate > 0f && cardWidthPx > 0f) {
                                DmOnlyMotion.rubberBand(candidate, cardWidthPx * 0.25f)
                            } else {
                                candidate
                            }
                            scope.launch { offsetX.snapTo(clamped) }

                            val pastNow = clamped <= -thresholdPx
                            if (pastNow != crossedThreshold) {
                                crossedThreshold = pastNow
                                haptics.tick()
                            }
                        },
                        onDragCancel = {
                            crossedThreshold = false
                            scope.launch {
                                if (reducedMotion) offsetX.snapTo(0f)
                                else offsetX.animateTo(0f, DmOnlyMotion.SwipeSpringFloat)
                            }
                        },
                        onDragEnd = {
                            val velocityX = velocityTracker.calculateVelocity().x
                            val projected = offsetX.value + DmOnlyMotion.projectMomentum(velocityX)
                            val shouldDismiss = offsetX.value <= -thresholdPx ||
                                (velocityX < -850f && abs(projected) > thresholdPx * 1.35f)

                            if (shouldDismiss && cardWidthPx > 0f) {
                                haptics.swipeCommit()
                                scope.launch {
                                    if (reducedMotion) {
                                        offsetX.animateTo(-cardWidthPx, tween(110))
                                    } else {
                                        offsetX.animateTo(
                                            targetValue = -cardWidthPx * 1.15f,
                                            animationSpec = DmOnlyMotion.SwipeSpringFloat,
                                            initialVelocity = velocityX
                                        )
                                    }
                                    onDismiss()
                                }
                            } else {
                                crossedThreshold = false
                                scope.launch {
                                    if (reducedMotion) {
                                        offsetX.snapTo(0f)
                                    } else {
                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = DmOnlyMotion.SwipeSpringFloat,
                                            initialVelocity = velocityX
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
                .clip(DmOnlyGeometry.ButtonShape)
                .background(colors.surface, DmOnlyGeometry.ButtonShape)
                .border(DmOnlyGeometry.BorderWidth, colors.border, DmOnlyGeometry.ButtonShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(DmOnlyGeometry.BadgeShape)
                            .background(badgeColor, DmOnlyGeometry.BadgeShape)
                            .border(1.4.dp, colors.border, DmOnlyGeometry.BadgeShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        BasicText(
                            text = item.category.label,
                            style = DmOnlyTheme.typography.monoBadge.copy(color = colors.inkOnAccent),
                            maxLines = 1
                        )
                    }
                    BasicText(
                        text = timestampLabel,
                        style = DmOnlyTheme.typography.monoTimestamp.copy(color = colors.inkSecondary),
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = item.previewText,
                    style = DmOnlyTheme.typography.body.copy(color = colors.ink),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(DmOnlyGeometry.ButtonShape)
                    .background(colors.surfaceAlt, DmOnlyGeometry.ButtonShape)
                    .border(1.5.dp, colors.border, DmOnlyGeometry.ButtonShape)
                    .clickable(role = Role.Button) {
                        haptics.reject()
                        onDismiss()
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = DmOnlyIcons.Close,
                    contentDescription = "Dismiss item",
                    colorFilter = ColorFilter.tint(colors.ink),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
