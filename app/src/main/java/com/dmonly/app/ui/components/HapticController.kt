package com.dmonly.app.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.dmonly.app.ui.theme.LocalHapticsEnabled

/**
 * Tactile haptic controller that feels crisp even on ERM motors (no amplitude/primitive support)
 * and when Android's global Touch Feedback setting is turned OFF.
 *
 * Strategy:
 * 1. Try View.performHapticFeedback(..., FLAG_IGNORE_VIEW_SETTING) first.
 * 2. If suppressed by OS (e.g. system TOUCH = OFF on Moto/Android 15), fire a short, crisp
 *    direct pulse via Vibrator using USAGE_HARDWARE_FEEDBACK (honoring the in-app toggle).
 */
class HapticController(
    private val view: View,
    private val enabledProvider: () -> Boolean
) {
    private val vibrator: Vibrator? = resolveVibrator(view.context)
    private val hardwareAttrs: VibrationAttributes? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_HARDWARE_FEEDBACK)
        } else {
            null
        }

    fun pressDown() = fire(
        constant = HapticFeedbackConstants.VIRTUAL_KEY,
        oneShotMs = 14L
    )

    fun release() = fire(
        constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            HapticFeedbackConstants.VIRTUAL_KEY_RELEASE
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        },
        oneShotMs = 9L
    )

    fun toggle(isOn: Boolean) = fire(
        constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (isOn) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        },
        oneShotMs = if (isOn) 20L else 12L
    )

    fun confirm() = fireWaveform(
        constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        },
        timings = longArrayOf(0L, 14L, 42L, 20L)
    )

    fun reject() = fireWaveform(
        constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        },
        timings = longArrayOf(0L, 22L, 38L, 22L)
    )

    fun tick() = fire(
        constant = HapticFeedbackConstants.CLOCK_TICK,
        oneShotMs = 11L
    )

    fun presetTap() = fire(
        constant = HapticFeedbackConstants.KEYBOARD_TAP,
        oneShotMs = 16L
    )

    fun swipeStart() = fire(
        constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_START
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        },
        oneShotMs = 10L
    )

    fun swipeCommit() = fire(
        constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_END
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        },
        oneShotMs = 20L
    )

    private fun fire(constant: Int, oneShotMs: Long) {
        if (!enabledProvider()) return
        val handled = view.performHapticFeedback(
            constant,
            HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
        )
        if (!handled) {
            vibrateOneShot(oneShotMs)
        }
    }

    private fun fireWaveform(constant: Int, timings: LongArray) {
        if (!enabledProvider()) return
        val handled = view.performHapticFeedback(
            constant,
            HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
        )
        if (!handled) {
            vibrateWaveform(timings)
        }
    }

    private fun vibrateOneShot(durationMs: Long) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            val effect = VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && hardwareAttrs != null) {
                v.vibrate(effect, hardwareAttrs)
            } else {
                v.vibrate(effect)
            }
        } catch (_: SecurityException) {
            // Permission unavailable; fail silently.
        }
    }

    private fun vibrateWaveform(timings: LongArray) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            val effect = VibrationEffect.createWaveform(timings, -1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && hardwareAttrs != null) {
                v.vibrate(effect, hardwareAttrs)
            } else {
                v.vibrate(effect)
            }
        } catch (_: SecurityException) {
            // Permission unavailable; fail silently.
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
fun rememberHapticController(): HapticController {
    val view = LocalView.current
    val enabled = LocalHapticsEnabled.current
    return remember(view, enabled) { HapticController(view) { enabled } }
}
