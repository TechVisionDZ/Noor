package dz.techvision.noor.ui.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Noor 1.5 design foundation.
 *
 * The system is built around three ideas borrowed from modern iOS interface
 * design and adapted to Compose:
 *
 *  - a warm, paper-like canvas with layered translucent panes floating on it;
 *  - a restrained two-colour identity (deep emerald + muted gold) on ivory for
 *    daylight and on near-black emerald for the night;
 *  - generous corner radii, hairline highlights and a single serif display
 *    voice, with a calm sans-serif for everything functional.
 *
 * Everything downstream (screens, components, navigation) reads these tokens
 * only, so the identity can evolve without touching screen code again.
 */

// ---------------------------------------------------------------------------
// Colour
// ---------------------------------------------------------------------------

@Immutable
data class NoorColors(
    val isDark: Boolean,

    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val onPrimarySoft: Color,

    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val onAccentSoft: Color,

    val background: Color,
    val surface: Color,
    val surfaceSecondary: Color,

    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val separator: Color,

    val danger: Color,
    val success: Color,

    /** Translucent pane fill used by glass surfaces. */
    val glassTint: Color,
    val glassTintStrong: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val glassShadow: Color,

    val heroTop: Color,
    val heroMiddle: Color,
    val heroBottom: Color,
    val onHero: Color,
    val heroAccent: Color,

    val auroraOne: Color,
    val auroraTwo: Color,
    val auroraThree: Color,
    val lattice: Color,
)

/** Daylight: warm ivory paper, deep emerald ink, muted gold. */
val IvoryPalette = NoorColors(
    isDark = false,
    primary = Color(0xFF0A5C42),
    onPrimary = Color(0xFFF7FFF9),
    primarySoft = Color(0xFFE1EFE7),
    onPrimarySoft = Color(0xFF073B2B),
    accent = Color(0xFF9A7526),
    onAccent = Color(0xFFFFFDF6),
    accentSoft = Color(0xFFF5EAD1),
    onAccentSoft = Color(0xFF4A3708),
    background = Color(0xFFF7F5EF),
    surface = Color(0xFFFFFFFF),
    surfaceSecondary = Color(0xFFF0EEE6),
    textPrimary = Color(0xFF0C1E17),
    textSecondary = Color(0xFF4B5F56),
    textTertiary = Color(0xFF82938B),
    separator = Color(0xFFE3E0D4),
    danger = Color(0xFFB3261E),
    success = Color(0xFF0A7A4C),
    glassTint = Color(0xB3FFFFFF),
    glassTintStrong = Color(0xE0FFFFFF),
    glassBorder = Color(0xCCFFFFFF),
    glassHighlight = Color(0x66FFFFFF),
    glassShadow = Color(0x14041B12),
    heroTop = Color(0xFF10674A),
    heroMiddle = Color(0xFF0A4A35),
    heroBottom = Color(0xFF06291E),
    onHero = Color(0xFFF5FBF7),
    heroAccent = Color(0xFFF0D79A),
    auroraOne = Color(0x554FB68A),
    auroraTwo = Color(0x44DCC07A),
    auroraThree = Color(0x3A7FCBB2),
    lattice = Color(0x120A5C42),
)

/** Night: deep emerald glass, soft mint light, warm gold. */
val NightPalette = NoorColors(
    isDark = true,
    primary = Color(0xFF7FDDBA),
    onPrimary = Color(0xFF03261B),
    primarySoft = Color(0xFF123A2D),
    onPrimarySoft = Color(0xFFB9EED8),
    accent = Color(0xFFE3C688),
    onAccent = Color(0xFF2B2107),
    accentSoft = Color(0xFF33290F),
    onAccentSoft = Color(0xFFF3E3B8),
    background = Color(0xFF050F0B),
    surface = Color(0xFF0C1A14),
    surfaceSecondary = Color(0xFF11241C),
    textPrimary = Color(0xFFF1F7F3),
    textSecondary = Color(0xFFA7BCB1),
    textTertiary = Color(0xFF728B81),
    separator = Color(0xFF1D352B),
    danger = Color(0xFFFF9A93),
    success = Color(0xFF6FD9A8),
    glassTint = Color(0x14FFFFFF),
    glassTintStrong = Color(0x22FFFFFF),
    glassBorder = Color(0x1FFFFFFF),
    glassHighlight = Color(0x26FFFFFF),
    glassShadow = Color(0x66000000),
    heroTop = Color(0xFF12503A),
    heroMiddle = Color(0xFF0B3627),
    heroBottom = Color(0xFF04150F),
    onHero = Color(0xFFF3FAF6),
    heroAccent = Color(0xFFEBD49C),
    auroraOne = Color(0x552E9A76),
    auroraTwo = Color(0x3DD3B269),
    auroraThree = Color(0x443A8574),
    lattice = Color(0x14A9E3C9),
)

// ---------------------------------------------------------------------------
// Typography
// ---------------------------------------------------------------------------

/**
 * A single type ramp. Display roles are serif (the reading voice); functional
 * roles are sans-serif, tightly tracked and generously led, matching the
 * proportions of a modern mobile operating system.
 */
@Immutable
data class NoorTypography(
    val largeTitle: TextStyle = TextStyle(
        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
        fontSize = 34.sp, lineHeight = 41.sp, letterSpacing = (-0.4).sp,
    ),
    val title1: TextStyle = TextStyle(
        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
        fontSize = 27.sp, lineHeight = 34.sp, letterSpacing = (-0.2).sp,
    ),
    val title2: TextStyle = TextStyle(
        fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = 0.sp,
    ),
    val title3: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.1).sp,
    ),
    val headline: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp, lineHeight = 23.sp, letterSpacing = (-0.1).sp,
    ),
    val body: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 23.sp, letterSpacing = 0.sp,
    ),
    val callout: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 15.sp, lineHeight = 21.sp, letterSpacing = 0.sp,
    ),
    val subheadline: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.05.sp,
    ),
    val footnote: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp,
    ),
    val caption: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.6.sp,
    ),
    val numeric: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light,
        fontSize = 38.sp, lineHeight = 44.sp, letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum",
    ),
    /** Vocalised Quranic Arabic: wide leading so tashkeel never collides. */
    val quranArabic: TextStyle = TextStyle(
        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal,
        fontSize = 27.sp, lineHeight = 52.sp, letterSpacing = 0.sp,
    ),
    /** Large Arabic display voice for adhkar and surah headings. */
    val arabicDisplay: TextStyle = TextStyle(
        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal,
        fontSize = 26.sp, lineHeight = 46.sp, letterSpacing = 0.sp,
    ),
)

val NoorType = NoorTypography()

// ---------------------------------------------------------------------------
// Shape, spacing, motion
// ---------------------------------------------------------------------------

/** Continuous-feeling corner scale: panes large, controls medium, tags pill. */
@Immutable
data class NoorShapeScale(
    val pane: Shape = RoundedCornerShape(30.dp),
    val card: Shape = RoundedCornerShape(24.dp),
    val control: Shape = RoundedCornerShape(18.dp),
    val field: Shape = RoundedCornerShape(16.dp),
    val sheet: Shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    val pill: Shape = CircleShape,
)

val NoorShapes = NoorShapeScale()

object NoorSpacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 28.dp
    val xxl: Dp = 36.dp
    val xxxl: Dp = 52.dp

    val screenPadding: Dp = 20.dp
    val cardPadding: Dp = 20.dp
    val minTouchTarget: Dp = 48.dp
    val readingMax: Dp = 460.dp
    val controlHeight: Dp = 52.dp
    val icon: Dp = 22.dp
    val iconSmall: Dp = 18.dp
}

object NoorMotion {
    const val quick = 140
    const val standard = 240
    const val gentle = 360

    val emphasis: Easing = CubicBezierEasing(0.22f, 0.61f, 0.36f, 1f)
    val exit: Easing = CubicBezierEasing(0.4f, 0f, 1f, 0.6f)

    fun <T> settle() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}

// ---------------------------------------------------------------------------
// Theme access
// ---------------------------------------------------------------------------

val LocalNoorColors = staticCompositionLocalOf { IvoryPalette }
val LocalNoorTypography = staticCompositionLocalOf { NoorType }

/** The scoped foreground, so nested content stays readable by default. */
val LocalNoorContentColor = staticCompositionLocalOf { Color.Unspecified }

object NoorDesign {
    val colors: NoorColors
        @Composable @ReadOnlyComposable
        get() = LocalNoorColors.current

    val type: NoorTypography
        @Composable @ReadOnlyComposable
        get() = LocalNoorTypography.current

    val shapes: NoorShapeScale get() = NoorShapes

    val isDark: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalNoorColors.current.isDark
}
