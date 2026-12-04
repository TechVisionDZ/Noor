package dz.techvision.noor.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dz.techvision.noor.ui.fluent.FluentTypography

/**
 * Font families.
 *
 * The Fluent interface uses one sans-serif family for every UI role. The
 * serif family is reserved for the Quran reader, where a Naskh-style face is
 * the appropriate reading voice.
 */
object NoorFonts {
    val Display: FontFamily = FontFamily.Serif
    val Body: FontFamily = FontFamily.SansSerif
}

/**
 * Semantic type roles used by the screens.
 *
 * They are extensions on [FluentTypography] rather than a second type system:
 * one ramp, read through stable names.
 */
val FluentTypography.noorDisplay: TextStyle get() = displayMedium
val FluentTypography.noorLargeTitle: TextStyle get() = headlineMedium
val FluentTypography.noorTitle: TextStyle get() = titleLarge
val FluentTypography.noorCardTitle: TextStyle get() = titleMedium
val FluentTypography.noorBody: TextStyle get() = bodyLarge
val FluentTypography.noorSecondary: TextStyle get() = bodyMedium
val FluentTypography.noorLabel: TextStyle get() = labelLarge
val FluentTypography.noorCaption: TextStyle get() = bodySmall

/**
 * The Arabic Quran text style.
 *
 * Vocalised Arabic needs far more leading than Latin copy, otherwise tashkeel
 * marks collide with the line above. Sized for sustained reading rather than
 * for fitting a screen.
 */
val FluentTypography.noorQuranArabic: TextStyle
    get() = TextStyle(
        fontFamily = NoorFonts.Display,
        fontWeight = FontWeight.Normal,
        fontSize = 26.sp,
        lineHeight = 52.sp,
        letterSpacing = 0.sp,
    )

/** Convenience access to the current Fluent typography ramp. */
@Composable
fun noorTypography(): FluentTypography = dz.techvision.noor.ui.fluent.FluentTheme.typography
