package com.dmonly.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dmonly.app.ui.theme.DmOnlyGeometry
import com.dmonly.app.ui.theme.DmOnlyIcons
import com.dmonly.app.ui.theme.DmOnlyMotion
import com.dmonly.app.ui.theme.DmOnlyTheme
import com.dmonly.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tactile Neo-Brutalist press-in modifier optimized for 120Hz displays:
 * drives translation and subtle mechanical scale strictly on the GPU graphicsLayer
 * with zero per-frame relayout or recomposition.
 */
fun Modifier.neoBrutalistClickable(
    enabled: Boolean = true,
    shadowOffset: Dp = DmOnlyGeometry.ShadowOffset,
    cornerRadius: Dp = DmOnlyGeometry.ButtonRadius,
    borderWidth: Dp = DmOnlyGeometry.BorderWidth,
    backgroundColor: Color,
    borderColor: Color,
    shadowColor: Color,
    role: Role = Role.Button,
    hapticOnPress: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val haptics = rememberHapticController()
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(interactionSource, enabled, hapticOnPress) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    if (enabled) {
                        isPressed = true
                        if (hapticOnPress) haptics.pressDown()
                    }
                }
                is PressInteraction.Release -> {
                    if (isPressed && hapticOnPress) haptics.release()
                    isPressed = false
                }
                is PressInteraction.Cancel -> isPressed = false
            }
        }
    }

    val pressFraction by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = if (reducedMotion) tween(0) else DmOnlyMotion.PressSpringFloat,
        label = "neoPressFraction"
    )
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    this
        .padding(end = shadowOffset, bottom = shadowOffset)
        .drawBehind {
            val radiusPx = cornerRadius.toPx()
            val shadowPx = shadowOffset.toPx()
            drawRoundRect(
                color = shadowColor,
                topLeft = Offset(shadowPx, shadowPx),
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
        }
        .graphicsLayer {
            val shift = shadowOffset.toPx() * pressFraction
            translationX = shift
            translationY = shift
            val scale = 1f - (0.012f * pressFraction)
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .background(backgroundColor, shape)
        .border(borderWidth, borderColor, shape)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}

/**
 * Pass-through wrapper (zero offscreen alpha saveLayer or mount delay) so screens
 * open and switch instantaneously at 120Hz.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        content()
    }
}

@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = DmOnlyTheme.colors.surface,
    borderColor: Color = DmOnlyTheme.colors.border,
    shadowColor: Color = DmOnlyTheme.colors.shadow,
    shadowOffset: Dp = DmOnlyGeometry.ShadowOffset,
    cornerRadius: Dp = DmOnlyGeometry.CardRadius,
    borderWidth: Dp = DmOnlyGeometry.BorderWidth,
    content: @Composable BoxScope.() -> Unit
) {
    val shape: Shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                val shadowPx = shadowOffset.toPx()
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(shadowPx, shadowPx),
                    size = size,
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            }
            .clip(shape)
            .background(backgroundColor, shape)
            .border(borderWidth, borderColor, shape),
        content = content
    )
}

@Composable
fun NeoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = DmOnlyTheme.colors.accentLime,
    contentColor: Color = DmOnlyTheme.colors.inkOnAccent,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    shadowOffset: Dp = DmOnlyGeometry.SmallShadowOffset,
    hapticOnPress: Boolean = true
) {
    val colors = DmOnlyTheme.colors
    val effectiveBg = if (enabled) backgroundColor else colors.mutedOff
    val effectiveFg = if (enabled) contentColor else colors.inkSecondary

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .neoBrutalistClickable(
                enabled = enabled,
                shadowOffset = shadowOffset,
                cornerRadius = DmOnlyGeometry.ButtonRadius,
                borderWidth = DmOnlyGeometry.BorderWidth,
                backgroundColor = effectiveBg,
                borderColor = colors.border,
                shadowColor = colors.shadow,
                hapticOnPress = hapticOnPress,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Image(
                    imageVector = icon,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(effectiveFg),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            BasicText(
                text = text,
                style = DmOnlyTheme.typography.button.copy(color = effectiveFg),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NeoBadgePill(
    text: String,
    backgroundColor: Color,
    contentColor: Color = DmOnlyTheme.colors.inkOnAccent,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = DmOnlyTheme.colors
    val haptics = rememberHapticController()
    val baseModifier = modifier
        .clip(DmOnlyGeometry.BadgeShape)
        .background(backgroundColor, DmOnlyGeometry.BadgeShape)
        .border(1.6.dp, colors.border, DmOnlyGeometry.BadgeShape)
        .let { m ->
            if (onClick != null) {
                m.clickable(role = Role.Button) {
                    haptics.tick()
                    onClick()
                }
            } else m
        }
        .padding(horizontal = 9.dp, vertical = 5.dp)

    Row(
        modifier = baseModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Image(
                imageVector = icon,
                contentDescription = null,
                colorFilter = ColorFilter.tint(contentColor),
                modifier = Modifier.size(11.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        BasicText(
            text = text,
            style = DmOnlyTheme.typography.monoBadge.copy(color = contentColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Custom chunky mechanical switch rendered entirely on drawBehind (GPU-only).
 */
@Composable
fun ChunkySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = DmOnlyTheme.colors.accentLime,
    inactiveColor: Color = DmOnlyTheme.colors.mutedOff
) {
    val colors = DmOnlyTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val haptics = rememberHapticController()

    val trackColor by animateColorAsState(
        targetValue = if (checked) activeColor else inactiveColor,
        animationSpec = tween(if (reducedMotion) 0 else 160),
        label = "switchTrackColor"
    )
    val thumbFraction by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (reducedMotion) tween(0) else DmOnlyMotion.SwitchSpringFloat,
        label = "switchThumbPos"
    )

    Box(
        modifier = modifier
            .size(width = 58.dp, height = 32.dp)
            .semantics {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                val next = !checked
                haptics.toggle(next)
                onCheckedChange(next)
            }
            .drawBehind {
                val borderPx = DmOnlyGeometry.BorderWidth.toPx()
                val cornerPx = 9.dp.toPx()

                drawRoundRect(
                    color = trackColor,
                    cornerRadius = CornerRadius(cornerPx, cornerPx)
                )
                drawRoundRect(
                    color = colors.border,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = borderPx)
                )

                val inset = 4.dp.toPx()
                val thumbSize = size.height - inset * 2f
                val travel = size.width - inset * 2f - thumbSize
                val thumbX = (inset + travel * thumbFraction).coerceIn(inset - 2f, size.width - thumbSize - inset + 2f)

                drawRoundRect(
                    color = colors.shadow,
                    topLeft = Offset(thumbX + 1.5.dp.toPx(), inset + 1.5.dp.toPx()),
                    size = Size(thumbSize, thumbSize),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawRoundRect(
                    color = colors.surface,
                    topLeft = Offset(thumbX, inset),
                    size = Size(thumbSize, thumbSize),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawRoundRect(
                    color = colors.border,
                    topLeft = Offset(thumbX, inset),
                    size = Size(thumbSize, thumbSize),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(width = borderPx)
                )

                // Tiny inner LED indicator dot inside the mechanical thumb
                drawCircle(
                    color = if (checked) activeColor else colors.mutedOff,
                    radius = 2.6.dp.toPx(),
                    center = Offset(thumbX + thumbSize / 2f, inset + thumbSize / 2f)
                )
            }
    )
}

@Composable
fun RollingCounter(
    count: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = DmOnlyTheme.typography.statCounter,
    color: Color = DmOnlyTheme.colors.ink
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(100)) togetherWith fadeOut(tween(100))
            } else {
                val upward = targetState >= initialState
                (slideInVertically(tween(220)) { h -> if (upward) h / 2 else -h / 2 } +
                    fadeIn(tween(160))) togetherWith
                    (slideOutVertically(tween(180)) { h -> if (upward) -h / 2 else h / 2 } +
                        fadeOut(tween(120)))
            }
        },
        modifier = modifier,
        label = "rollingCounter"
    ) { value ->
        BasicText(
            text = value.toString(),
            style = style.copy(color = color),
            maxLines = 1
        )
    }
}

@Composable
fun NeoInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    buttonColor: Color = DmOnlyTheme.colors.accentLime
) {
    val colors = DmOnlyTheme.colors
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) buttonColor else colors.border,
        animationSpec = tween(140),
        label = "inputFocusBorder"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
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
            if (value.isEmpty()) {
                BasicText(
                    text = placeholder,
                    style = DmOnlyTheme.typography.bodySmall.copy(color = colors.inkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = DmOnlyTheme.typography.body.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.ink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onAdd() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }

        NeoButton(
            text = "Add",
            icon = DmOnlyIcons.Plus,
            backgroundColor = buttonColor,
            onClick = onAdd,
            hapticOnPress = false
        )
    }
}

@Composable
fun NeoChip(
    label: String,
    backgroundColor: Color,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DmOnlyTheme.colors
    val haptics = rememberHapticController()
    Row(
        modifier = modifier
            .clip(DmOnlyGeometry.ButtonShape)
            .background(backgroundColor, DmOnlyGeometry.ButtonShape)
            .border(1.8.dp, colors.border, DmOnlyGeometry.ButtonShape)
            .clickable(role = Role.Button) {
                haptics.reject()
                onRemove()
            }
            .padding(start = 10.dp, end = 7.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = label,
            style = DmOnlyTheme.typography.monoBadge.copy(color = colors.inkOnAccent),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(5.dp))
        Image(
            imageVector = DmOnlyIcons.Close,
            contentDescription = "Remove $label",
            colorFilter = ColorFilter.tint(colors.inkOnAccent),
            modifier = Modifier.size(11.dp)
        )
    }
}

@Composable
fun AnimatedNoiseBar(
    percent: Int,
    modifier: Modifier = Modifier
) {
    val colors = DmOnlyTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val animatedFraction by animateFloatAsState(
        targetValue = (percent.coerceIn(0, 100)) / 100f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "noiseBarFill"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(DmOnlyGeometry.BadgeShape)
            .drawBehind {
                drawRoundRect(
                    color = colors.surfaceAlt,
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                val fillW = (size.width * animatedFraction).coerceAtLeast(if (percent > 0) size.height else 0f)
                if (fillW > 0f) {
                    drawRoundRect(
                        color = colors.accentBrandCoral,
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
