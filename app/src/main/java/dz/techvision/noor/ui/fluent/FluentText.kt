package dz.techvision.noor.ui.fluent

import androidx.compose.foundation.Image
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

/**
 * Fluent text.
 *
 * Built on [BasicText] so the component owns its typography outright: there is
 * no Material type provider underneath. The style defaults to the Fluent body
 * role and the colour defaults to the surrounding Fluent content colour, so a
 * screen never has to repeat either.
 */
@Composable
fun FluentText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    val resolvedStyle = resolveTextStyle(
        base = style ?: FluentTheme.typography.bodyLarge,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
    )
    BasicText(
        text = text,
        modifier = modifier,
        style = resolvedStyle,
        onTextLayout = onTextLayout,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
    )
}

/** Builds the final [TextStyle], resolving theme-relative defaults. */
@Composable
@ReadOnlyComposable
internal fun resolveTextStyle(
    base: TextStyle,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
): TextStyle {
    val contentColor = LocalFluentContentColor.current
    val resolvedColor = when {
        color != Color.Unspecified -> color
        contentColor != Color.Unspecified -> contentColor
        base.color != Color.Unspecified -> base.color
        else -> FluentLightColors.onSurface
    }
    var resolved = base.copy(color = resolvedColor)
    if (fontSize != TextUnit.Unspecified) resolved = resolved.copy(fontSize = fontSize)
    if (fontWeight != null) resolved = resolved.copy(fontWeight = fontWeight)
    if (fontStyle != null) resolved = resolved.copy(fontStyle = fontStyle)
    if (fontFamily != null) resolved = resolved.copy(fontFamily = fontFamily)
    if (letterSpacing != TextUnit.Unspecified) resolved = resolved.copy(letterSpacing = letterSpacing)
    if (textDecoration != null) resolved = resolved.copy(textDecoration = textDecoration)
    if (textAlign != null) resolved = resolved.copy(textAlign = textAlign)
    if (lineHeight != TextUnit.Unspecified) resolved = resolved.copy(lineHeight = lineHeight)
    return resolved
}

/**
 * Fluent icon.
 *
 * The icon is drawn from a vector (or painter) with an explicit tint rather
 * than a themed icon component, and always reports a description to TalkBack
 * when one is supplied.
 */
@Composable
fun FluentIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    val resolved = resolveIconTint(tint)
    Image(
        painter = rememberVectorPainter(imageVector),
        contentDescription = contentDescription,
        modifier = modifier,
        colorFilter = if (resolved == Color.Unspecified) null else ColorFilter.tint(resolved),
    )
}

@Composable
fun FluentIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    val resolved = resolveIconTint(tint)
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        colorFilter = if (resolved == Color.Unspecified) null else ColorFilter.tint(resolved),
    )
}

/** Asset-backed icon that keeps the artwork's own colours. */
@Composable
fun FluentImage(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Image(painter = painter, contentDescription = contentDescription, modifier = modifier)
}

@Composable
@ReadOnlyComposable
private fun resolveIconTint(tint: Color): Color {
    if (tint != Color.Unspecified) return tint
    val contentColor = LocalFluentContentColor.current
    if (contentColor != Color.Unspecified) return contentColor
    return FluentTheme.colors.onSurfaceVariant
}

/** Invisible marker so decorative icons are skipped by accessibility services. */
internal fun Modifier.fluentDecorative(): Modifier = this.semantics { contentDescription = "" }

/** Standard Fluent spacing between an icon and its label. */
internal val FluentIconLabelGap = 8.dp
