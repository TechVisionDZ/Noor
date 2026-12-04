package dz.techvision.noor.ui.fluent

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import dz.techvision.noor.ui.theme.NoorFonts

/**
 * Fluent Design 2 design tokens.
 *
 * The structure follows Microsoft's Fluent 2 system: a layered neutral canvas,
 * white/solid content layers, hairline strokes instead of heavy shadows, an
 * accent reserved for interactive elements, and a 4-point spacing grid.
 *
 * The palette is NOOR's own brand identity (deep emerald and warm gold) applied
 * to that structure — Fluent supplies the system, not the colours.
 */

// ---------------------------------------------------------------------------
// Colour
// ---------------------------------------------------------------------------

@Immutable
data class FluentColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val inversePrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceBright: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outline: Color,
    val outlineVariant: Color,
    val scrim: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    /** Decorative brand gold. Never used for body text. */
    val brandGold: Color,
    /** Text-safe gold for captions and accents on light surfaces. */
    val brandGoldText: Color,
    /** Fluent "layer" fill for chrome such as navigation surfaces. */
    val acrylicLayer: Color,
) {
    val isLight: Boolean get() = surface.luminance() > 0.5f

    private fun Color.luminance(): Float {
        fun channel(c: Float): Float =
            if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).let { it * it * it }
        return 0.2126f * channel(red.coerceIn(0f, 1f)) +
            0.7152f * channel(green.coerceIn(0f, 1f)) +
            0.0722f * channel(blue.coerceIn(0f, 1f))
    }
}

/** Resolves a readable foreground for a known Fluent surface colour. */
@ReadOnlyComposable
fun FluentColors.contentColorFor(background: Color): Color = when (background) {
    primary, secondary -> onPrimary
    primaryContainer -> onPrimaryContainer
    secondaryContainer -> onSecondaryContainer
    tertiaryContainer -> onTertiaryContainer
    errorContainer -> onErrorContainer
    error -> onError
    inverseSurface -> inverseOnSurface
    surfaceContainerLowest, surfaceContainerLow, surfaceContainer,
    surfaceContainerHigh, surfaceContainerHighest, surfaceBright, surfaceVariant -> onSurface
    background -> onBackground
    else -> onSurface
}

val FluentLightColors = FluentColors(
    // Deep emerald accent with a Fluent-like clarity.
    primary = Color(0xFF0B6B3A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDEFE4),
    onPrimaryContainer = Color(0xFF042917),
    inversePrimary = Color(0xFF8FD9AE),
    secondary = Color(0xFF1F6F4C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6F2EB),
    onSecondaryContainer = Color(0xFF07291A),
    tertiary = Color(0xFF8A6A12),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFBF2D8),
    onTertiaryContainer = Color(0xFF3F3008),
    error = Color(0xFFC42B1C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDE7E9),
    onErrorContainer = Color(0xFF45191B),
    background = Color(0xFFF3F5F4),
    onBackground = Color(0xFF1A1C1B),
    surface = Color(0xFFF3F5F4),
    onSurface = Color(0xFF1A1C1B),
    surfaceVariant = Color(0xFFEDF1EF),
    onSurfaceVariant = Color(0xFF56605B),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFBFA),
    surfaceContainer = Color(0xFFF3F5F4),
    surfaceContainerHigh = Color(0xFFEDF0EE),
    surfaceContainerHighest = Color(0xFFE5EAE7),
    outline = Color(0xFFC9D2CD),
    outlineVariant = Color(0xFFE2E8E4),
    scrim = Color(0x8A000000),
    inverseSurface = Color(0xFF2B2E2C),
    inverseOnSurface = Color(0xFFF1F4F2),
    brandGold = Color(0xFFC9A227),
    brandGoldText = Color(0xFF7A5C00),
    acrylicLayer = Color(0xF7F8F9F8),
)

val FluentDarkColors = FluentColors(
    primary = Color(0xFF79D2A3),
    onPrimary = Color(0xFF04291A),
    primaryContainer = Color(0xFF123D27),
    onPrimaryContainer = Color(0xFFCDEEDB),
    inversePrimary = Color(0xFF0B6B3A),
    secondary = Color(0xFF9AD9BC),
    onSecondary = Color(0xFF06281B),
    secondaryContainer = Color(0xFF17392A),
    onSecondaryContainer = Color(0xFFD3EEDF),
    tertiary = Color(0xFFE7C86A),
    onTertiary = Color(0xFF3A2D05),
    tertiaryContainer = Color(0xFF3E3413),
    onTertiaryContainer = Color(0xFFF8EDC9),
    error = Color(0xFFFF99A4),
    onError = Color(0xFF5A0A11),
    errorContainer = Color(0xFF54171C),
    onErrorContainer = Color(0xFFFFDADB),
    background = Color(0xFF1B1D1C),
    onBackground = Color(0xFFF1F4F2),
    surface = Color(0xFF1B1D1C),
    onSurface = Color(0xFFF1F4F2),
    surfaceVariant = Color(0xFF2B302D),
    onSurfaceVariant = Color(0xFFA8B3AD),
    surfaceBright = Color(0xFF3A3F3C),
    surfaceContainerLowest = Color(0xFF171918),
    surfaceContainerLow = Color(0xFF202322),
    surfaceContainer = Color(0xFF242726),
    surfaceContainerHigh = Color(0xFF2A2E2C),
    surfaceContainerHighest = Color(0xFF313633),
    outline = Color(0xFF3C423E),
    outlineVariant = Color(0xFF2F3431),
    scrim = Color(0xA6000000),
    inverseSurface = Color(0xFFF1F4F2),
    inverseOnSurface = Color(0xFF1B1D1C),
    brandGold = Color(0xFFD9B94A),
    brandGoldText = Color(0xFFEFD98A),
    acrylicLayer = Color(0xF71F2321),
)

// ---------------------------------------------------------------------------
// Typography
// ---------------------------------------------------------------------------

/**
 * Fluent type ramp. One sans-serif family across display, body and numeric
 * roles keeps the interface calm and legible; the Arabic Quran text keeps its
 * own dedicated style in `ui/theme/Type.kt`.
 */
@Immutable
data class FluentTypography(
    val displayLarge: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.Bold,
        fontSize = 52.sp, lineHeight = 60.sp, letterSpacing = (-0.5).sp,
    ),
    val displayMedium: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.Bold,
        fontSize = 40.sp, lineHeight = 48.sp, letterSpacing = (-0.4).sp,
    ),
    val displaySmall: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.2).sp,
    ),
    val headlineLarge: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.2).sp,
    ),
    val headlineMedium: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = (-0.1).sp,
    ),
    val headlineSmall: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp, lineHeight = 28.sp, letterSpacing = 0.sp,
    ),
    val titleLarge: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp, lineHeight = 26.sp, letterSpacing = 0.sp,
    ),
    val titleMedium: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp,
    ),
    val titleSmall: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp,
    ),
    val bodyLarge: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.1.sp,
    ),
    val bodyMedium: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.15.sp,
    ),
    val bodySmall: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp,
    ),
    val labelLarge: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp,
    ),
    val labelMedium: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp,
    ),
    val labelSmall: TextStyle = TextStyle(
        fontFamily = NoorFonts.Body, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.4.sp,
    ),
)

/** Default Fluent ramp (Noor brand). */
val NoorFluentTypography = FluentTypography()

// ---------------------------------------------------------------------------
// Shape, spacing, elevation, motion
// ---------------------------------------------------------------------------

/** Fluent corner radii: tight controls, softer surfaces. */
object FluentShapes {
    val extraSmall: Shape = RoundedCornerShape(4.dp)
    val small: Shape = RoundedCornerShape(4.dp)
    val medium: Shape = RoundedCornerShape(8.dp)
    val large: Shape = RoundedCornerShape(12.dp)
    val extraLarge: Shape = RoundedCornerShape(16.dp)
    val circle: Shape = CircleShape
    val pill: Shape = RoundedCornerShape(percent = 50)
}

/** 4-point layout grid used by every Fluent surface. */
object FluentSpacing {
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val s: Dp = 8.dp
    val m: Dp = 12.dp
    val l: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 48.dp

    /** Minimum accessible touch target. */
    val minTouchTarget: Dp = 48.dp

    /** Comfortable reading measure for long-form copy. */
    val readingMax: Dp = 440.dp

    // Control metrics
    val buttonHeight: Dp = 40.dp
    val largeButtonHeight: Dp = 48.dp
    val textFieldHeight: Dp = 48.dp
    val appBarHeight: Dp = 56.dp
    val iconSize: Dp = 20.dp
    val largeIconSize: Dp = 24.dp
    val listItemMinHeight: Dp = 56.dp
}

/** Fluent depth: layer fills and 1px strokes carry the hierarchy. */
object FluentElevation {
    val level0: Dp = 0.dp
    val level1: Dp = 2.dp
    val level2: Dp = 4.dp
    val level3: Dp = 8.dp
    val level4: Dp = 16.dp

    /** Standard 1dp hairline used for cards, inputs and chrome. */
    val stroke: Dp = 1.dp
}

/** Motion tokens: short, purposeful, never decorative. */
object FluentMotion {
    const val instant = 60
    const val fast = 120
    const val normal = 200
    const val slow = 300
    const val deliberate = 420

    val standard: Easing = CubicBezierEasing(0.33f, 0f, 0.67f, 1f)
    val decelerate: Easing = CubicBezierEasing(0.1f, 0.9f, 0.2f, 1f)
    val accelerate: Easing = CubicBezierEasing(0.7f, 0f, 1f, 0.5f)
}

// ---------------------------------------------------------------------------
// Theme access
// ---------------------------------------------------------------------------

val LocalFluentColors = staticCompositionLocalOf { FluentLightColors }
val LocalFluentTypography = staticCompositionLocalOf { NoorFluentTypography }
val LocalFluentIsDark = staticCompositionLocalOf { false }

/** In-scope foreground colour, so nested content stays readable by default. */
val LocalFluentContentColor = staticCompositionLocalOf { Color.Unspecified }

/** Fluent theme access point, mirroring the ergonomics of a design system. */
object FluentTheme {
    val colors: FluentColors
        @androidx.compose.runtime.Composable
        @ReadOnlyComposable
        get() = LocalFluentColors.current

    val typography: FluentTypography
        @androidx.compose.runtime.Composable
        @ReadOnlyComposable
        get() = LocalFluentTypography.current

    val shapes: FluentShapes get() = FluentShapes

    val isDark: Boolean
        @androidx.compose.runtime.Composable
        @ReadOnlyComposable
        get() = LocalFluentIsDark.current
}

/** Kept for readability where a font family is needed directly. */
internal val FluentTextFamily: FontFamily = FontFamily.SansSerif
