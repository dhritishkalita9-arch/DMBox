package com.dmonly.app.ui.theme

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs

val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Finite, velocity-aware physics springs tuned for 120Hz displays with
 * zero infinite background animations so battery stays ice-cold.
 */
object DmOnlyMotion {
    /** Mechanical keycap press-in spring (drives GPU translation & scale). */
    val PressSpringFloat = spring<Float>(dampingRatio = 0.68f, stiffness = 740f)

    /** Chunky mechanical switch thumb spring with subtle tactile bounce. */
    val SwitchSpringFloat = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = 540f
    )

    /** Collapsible rule section settle spring (low overshoot). */
    val ExpandSpring = spring<IntSize>(
        dampingRatio = 0.86f,
        stiffness = 440f
    )

    /** Directional tab transition slide spring (critically damped feel). */
    val TabSlideSpring = spring<IntOffset>(
        dampingRatio = 0.88f,
        stiffness = 500f
    )

    /** Velocity-aware swipe settle spring. */
    val SwipeSpringFloat = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = 460f
    )

    /** Finite icon punch spring when arming/disarming the shield. */
    val PunchSpringFloat = spring<Float>(
        dampingRatio = 0.52f,
        stiffness = 520f
    )

    /** Progressive edge resistance past a drag boundary. */
    fun rubberBand(overshoot: Float, dimension: Float, constant: Float = 0.55f): Float {
        if (dimension <= 0f) return 0f
        return (overshoot * dimension * constant) / (dimension + constant * abs(overshoot))
    }

    /** Exponential-decay momentum projection for velocity-aware flick dismissal. */
    fun projectMomentum(velocityPxPerSec: Float, decelerationRate: Float = 0.996f): Float {
        return (velocityPxPerSec / 1000f) * decelerationRate / (1f - decelerationRate)
    }
}

private fun isAnimatorScaleZero(contentResolver: ContentResolver): Boolean {
    return try {
        Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    } catch (_: Exception) {
        false
    }
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    val resolver = context.contentResolver
    var reduced by remember { mutableStateOf(isAnimatorScaleZero(resolver)) }

    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = isAnimatorScaleZero(resolver)
            }
        }
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        if (uri != null) {
            resolver.registerContentObserver(uri, false, observer)
        }
        onDispose {
            resolver.unregisterContentObserver(observer)
        }
    }

    return reduced
}
