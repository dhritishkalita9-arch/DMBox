package com.dmonly.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dmonly.app.R

/**
 * Bundled SIL OFL Space Mono (100% offline — zero downloadable font / INTERNET usage).
 */
val SpaceMonoFamily: FontFamily = FontFamily(
    Font(R.font.space_mono_regular, FontWeight.Normal),
    Font(R.font.space_mono_regular, FontWeight.Medium),
    Font(R.font.space_mono_bold, FontWeight.SemiBold),
    Font(R.font.space_mono_bold, FontWeight.Bold),
    Font(R.font.space_mono_bold, FontWeight.ExtraBold),
    Font(R.font.space_mono_bold, FontWeight.Black)
)

@Immutable
data class DmOnlyColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val inkSecondary: Color,
    val border: Color,
    val shadow: Color,
    val mutedOff: Color,
    val accentLime: Color,
    val accentAmber: Color,
    val accentCoral: Color,
    val accentLavender: Color,
    val accentViolet: Color,
    val accentBrandCoral: Color,
    val inkOnAccent: Color,
    val inkOnViolet: Color
)

/**
 * Ceramic White palette harmonized with the DMbox A3 Liquid Glass app icon:
 * pure ceramic surfaces, cool whisper-pearl canvas, obsidian ink, coral-magenta & violet accents.
 */
val LightColors = DmOnlyColors(
    isDark = false,
    canvas = Color(0xFFF4F6FA),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFE9EDF5),
    ink = Color(0xFF0E1117),
    inkSecondary = Color(0xFF4F5666),
    border = Color(0xFF0E1117),
    shadow = Color(0xFF0E1117),
    mutedOff = Color(0xFFD8DEE9),
    accentLime = Color(0xFFB9F638),
    accentAmber = Color(0xFFFFC130),
    accentCoral = Color(0xFFFF5C72),
    accentLavender = Color(0xFFCBBFFF),
    accentViolet = Color(0xFF6644F8),
    accentBrandCoral = Color(0xFFFF4A73),
    inkOnAccent = Color(0xFF0E1117),
    inkOnViolet = Color(0xFFFFFFFF)
)

val DarkColors = DmOnlyColors(
    isDark = true,
    canvas = Color(0xFF090B10),
    surface = Color(0xFF131720),
    surfaceAlt = Color(0xFF1C212E),
    ink = Color(0xFFF2F5FB),
    inkSecondary = Color(0xFF9EA7B8),
    border = Color(0xFFE6ECF5),
    shadow = Color(0xFF000000),
    mutedOff = Color(0xFF262C3B),
    accentLime = Color(0xFFB9F638),
    accentAmber = Color(0xFFFFC130),
    accentCoral = Color(0xFFFF5C72),
    accentLavender = Color(0xFFCBBFFF),
    accentViolet = Color(0xFF7A5CFF),
    accentBrandCoral = Color(0xFFFF4A73),
    inkOnAccent = Color(0xFF0E1117),
    inkOnViolet = Color(0xFFFFFFFF)
)

@Immutable
data class DmOnlyTypography(
    // Space Mono tuned with optical size-specific tracking & leading
    val displayHero: TextStyle = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.8).sp
    ),
    val displayTitle: TextStyle = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.5).sp
    ),
    val sectionHeader: TextStyle = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.7.sp
    ),
    val cardTitle: TextStyle = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = (-0.2).sp
    ),
    val body: TextStyle = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    val bodySmall: TextStyle = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    val button: TextStyle = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.35.sp
    ),
    val statCounter: TextStyle = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 38.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum"
    ),
    val monoBadge: TextStyle = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.45.sp,
        fontFeatureSettings = "tnum"
    ),
    val monoTimestamp: TextStyle = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = "tnum"
    )
)

object DmOnlyGeometry {
    val BorderWidth: Dp = 2.dp
    val ShadowOffset: Dp = 4.dp
    val SmallShadowOffset: Dp = 2.dp
    val CardRadius: Dp = 14.dp
    val ButtonRadius: Dp = 10.dp
    val CardShape = RoundedCornerShape(CardRadius)
    val ButtonShape = RoundedCornerShape(ButtonRadius)
    val BadgeShape = RoundedCornerShape(50)
}

private val LocalDmOnlyColors = staticCompositionLocalOf { LightColors }
private val LocalDmOnlyTypography = staticCompositionLocalOf { DmOnlyTypography() }
val LocalHapticsEnabled = staticCompositionLocalOf { true }

object DmOnlyTheme {
    val colors: DmOnlyColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDmOnlyColors.current

    val typography: DmOnlyTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalDmOnlyTypography.current
}

@Composable
fun DmOnlyTheme(
    darkTheme: Boolean,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkColors else LightColors
    val reducedMotion = rememberReducedMotion()
    CompositionLocalProvider(
        LocalDmOnlyColors provides palette,
        LocalDmOnlyTypography provides DmOnlyTypography(),
        LocalReducedMotion provides reducedMotion,
        LocalHapticsEnabled provides hapticsEnabled,
        content = content
    )
}
