package dz.techvision.noor.ui.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

// ---------------------------------------------------------------------------
// Text and icons
// ---------------------------------------------------------------------------

/**
 * The single text primitive used by the app. Typography defaults to the body
 * role and colour to the scoped foreground, so a screen never repeats either.
 */
@Composable
fun NoorText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = NoorDesign.type.body,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    textDecoration: TextDecoration? = null,
    textDirection: TextDirection? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    maxLines: Int = Int.MAX_VALUE,
    softWrap: Boolean = true,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    val resolved = resolveNoorStyle(
        base = style,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        lineHeight = lineHeight,
        textAlign = textAlign,
        textDecoration = textDecoration,
        textDirection = textDirection,
    )
    BasicText(
        text = text,
        modifier = modifier,
        style = resolved,
        onTextLayout = onTextLayout,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
    )
}

@Composable
private fun resolveNoorStyle(
    base: TextStyle,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight?,
    fontStyle: FontStyle?,
    fontFamily: FontFamily?,
    letterSpacing: TextUnit,
    lineHeight: TextUnit,
    textAlign: TextAlign?,
    textDecoration: TextDecoration?,
    textDirection: TextDirection?,
): TextStyle {
    val scoped = LocalNoorContentColor.current
    val fallback = NoorDesign.colors.textPrimary
    val resolvedColor = when {
        color != Color.Unspecified -> color
        scoped != Color.Unspecified -> scoped
        base.color != Color.Unspecified -> base.color
        else -> fallback
    }
    var out = base.copy(color = resolvedColor)
    if (fontSize != TextUnit.Unspecified) out = out.copy(fontSize = fontSize)
    if (fontWeight != null) out = out.copy(fontWeight = fontWeight)
    if (fontStyle != null) out = out.copy(fontStyle = fontStyle)
    if (fontFamily != null) out = out.copy(fontFamily = fontFamily)
    if (letterSpacing != TextUnit.Unspecified) out = out.copy(letterSpacing = letterSpacing)
    if (lineHeight != TextUnit.Unspecified) out = out.copy(lineHeight = lineHeight)
    if (textAlign != null) out = out.copy(textAlign = textAlign)
    if (textDecoration != null) out = out.copy(textDecoration = textDecoration)
    if (textDirection != null) out = out.copy(textDirection = textDirection)
    return out
}

/** Tinted glyph from the Noor family. */
@Composable
fun NoorIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: Dp = NoorSpacing.icon,
) {
    val scoped = LocalNoorContentColor.current
    val resolved = when {
        tint != Color.Unspecified -> tint
        scoped != Color.Unspecified -> scoped
        else -> NoorDesign.colors.textSecondary
    }
    androidx.compose.foundation.Image(
        painter = rememberVectorPainter(icon),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(resolved),
    )
}

// ---------------------------------------------------------------------------
// Buttons
// ---------------------------------------------------------------------------

private val ButtonShape = RoundedCornerShape(18.dp)

/**
 * Primary action: an emerald capsule with a warm sheen and a soft shadow.
 * Height is 52dp so it clears the accessible touch target comfortably.
 */
@Composable
fun NoorPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
) {
    val colors = NoorDesign.colors
    val container = if (containerColor == Color.Unspecified) colors.primary else containerColor
    val content = if (contentColor == Color.Unspecified) colors.onPrimary else contentColor
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(NoorSpacing.controlHeight)
            .graphicsLayer { alpha = if (enabled && !loading) 1f else 0.55f }
            .clip(ButtonShape)
            .background(
                Brush.verticalGradient(
                    listOf(container.copy(alpha = 0.96f), container),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = if (colors.isDark) 0.18f else 0.24f), ButtonShape)
            .noorPressable(enabled = enabled && !loading, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            NoorSpinner(color = content, size = 20.dp)
        } else {
            NoorText(
                text = text,
                style = NoorDesign.type.headline,
                color = content,
                maxLines = 1,
            )
        }
    }
}

/** Secondary action: glass pill with an emerald label. */
@Composable
fun NoorSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = NoorDesign.colors
    GlassPane(
        modifier = modifier
            .fillMaxWidth()
            .height(NoorSpacing.controlHeight),
        shape = ButtonShape,
        elevated = false,
        onClick = if (enabled) onClick else null,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            NoorText(
                text = text,
                style = NoorDesign.type.headline,
                color = if (enabled) colors.primary else colors.textTertiary,
            )
        }
    }
}

/** Borderless text action. */
@Composable
fun NoorTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Color.Unspecified,
) {
    val colors = NoorDesign.colors
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .noorPressable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        NoorText(
            text = text,
            style = NoorDesign.type.callout,
            color = when {
                color != Color.Unspecified -> color
                enabled -> colors.primary
                else -> colors.textTertiary
            },
        )
    }
}

/** Circular glass icon control with a 48dp touch target. */
@Composable
fun NoorIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
    containerColor: Color = Color.Unspecified,
    size: Dp = 44.dp,
) {
    val colors = NoorDesign.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (containerColor == Color.Unspecified) {
                    colors.glassTint
                } else {
                    containerColor
                },
            )
            .border(
                1.dp,
                if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.7f),
                CircleShape,
            )
            .noorPressable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        NoorIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = when {
                tint != Color.Unspecified -> tint
                enabled -> colors.textPrimary
                else -> colors.textTertiary
            },
            size = 20.dp,
        )
    }
}

/** Tag / filter capsule. */
@Composable
fun NoorChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = NoorDesign.colors
    val container by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.glassTint,
        animationSpec = tween(NoorMotion.standard),
        label = "noor_chip_container",
    )
    val content = if (selected) colors.onPrimary else colors.textSecondary
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .background(container)
            .border(
                1.dp,
                if (selected) {
                    colors.primary.copy(alpha = 0.4f)
                } else if (colors.isDark) {
                    Color.White.copy(alpha = 0.10f)
                } else {
                    Color.White.copy(alpha = 0.65f)
                },
                CircleShape,
            )
            .noorPressable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        NoorText(
            text = label,
            style = NoorDesign.type.footnote,
            color = content,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Toggles, indicators
// ---------------------------------------------------------------------------

/** iOS-proportioned switch built from primitives, no Material involved. */
@Composable
fun NoorSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = NoorDesign.colors
    val track by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.textTertiary.copy(alpha = 0.35f),
        animationSpec = tween(NoorMotion.standard),
        label = "noor_switch_track",
    )
    val knobOffset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(NoorMotion.standard, easing = NoorMotion.emphasis),
        label = "noor_switch_knob",
    )
    Box(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .clip(CircleShape)
            .background(track)
            .noorPressable(
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            ),
    ) {
        Box(
            Modifier
                .padding(2.dp)
                .offset(x = knobOffset)
                .size(27.dp)
                .background(Color.White, CircleShape)
                .border(0.5.dp, Color.Black.copy(alpha = 0.06f), CircleShape),
        )
    }
}

/** Rounded linear progress with an emerald-to-gold sweep. */
@Composable
fun NoorProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp,
) {
    val colors = NoorDesign.colors
    val clamped by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(NoorMotion.gentle, easing = NoorMotion.emphasis),
        label = "noor_progress",
    )
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val radius = size.height / 2f
        drawRoundRect(
            color = colors.textTertiary.copy(alpha = 0.22f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
        )
        if (clamped > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(colors.primary, colors.accent)),
                size = Size(size.width * clamped, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            )
        }
    }
}

/** Circular progress ring used by the tasbih and the prayer dial. */
@Composable
fun NoorProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 10.dp,
    color: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified,
) {
    val colors = NoorDesign.colors
    val ring = if (color == Color.Unspecified) colors.primary else color
    val track = if (trackColor == Color.Unspecified) colors.textTertiary.copy(alpha = 0.18f) else trackColor
    Canvas(modifier) {
        val stroke = strokeWidth.toPx()
        val inset = stroke / 2f
        drawArc(
            color = track,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        run {
            val sweep = 360f * progress.coerceIn(0f, 1f)
            if (sweep > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(ring, colors.accent, ring)),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
    }
}

@Composable
fun NoorSpinner(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    size: Dp = 24.dp,
    strokeWidth: Dp = 2.5.dp,
) {
    val colors = NoorDesign.colors
    val tint = if (color == Color.Unspecified) colors.primary else color
    val rotation = rememberInfiniteRotation()
    Canvas(
        modifier
            .size(size)
            .graphicsLayer { rotationZ = rotation },
    ) {
        drawArc(
            color = tint.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            color = tint,
            startAngle = -90f,
            sweepAngle = 96f,
            useCenter = false,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun rememberInfiniteRotation(): Float {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "noor_spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(900, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "noor_spin_angle",
    )
    return angle
}

// ---------------------------------------------------------------------------
// Fields and selection
// ---------------------------------------------------------------------------

/** Glass text field with a floating label and an optional leading glyph. */
@Composable
fun NoorTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    contentDescription: String? = null,
    inputModifier: Modifier = Modifier,
) {
    val colors = NoorDesign.colors
    val borderColor = if (isError) colors.danger else colors.glassBorder
    Column(modifier) {
        if (label != null) {
            NoorText(
                text = label,
                style = NoorDesign.type.caption,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .clip(NoorShapes.field)
                .background(colors.glassTint)
                .border(1.dp, borderColor, NoorShapes.field)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (leadingIcon != null) {
                NoorIcon(leadingIcon, null, tint = colors.textTertiary, size = 18.dp)
            }
            Box(Modifier.weight(1f)) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = NoorDesign.type.body.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.primary),
                    singleLine = singleLine,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(inputModifier)
                        .then(
                            if (contentDescription != null) {
                                Modifier.semantics { this.contentDescription = contentDescription }
                            } else {
                                Modifier
                            },
                        ),
                )
                if (value.isEmpty()) {
                    NoorText(
                        text = placeholder,
                        style = NoorDesign.type.body,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
            }
            trailing?.invoke(this)
        }
    }
}

/** Minimal slider with a glass track and an emerald thumb. */
@Composable
fun NoorSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = NoorDesign.colors
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    val ratio = (change.position.x / size.width).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + ratio * span)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().height(6.dp)) {
            val radius = size.height / 2f
            drawRoundRect(
                color = colors.textTertiary.copy(alpha = 0.25f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(colors.primary, colors.accent)),
                size = Size(size.width * fraction, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .padding(horizontal = 0.dp),
        ) {
            Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                val x = size.width * fraction
                drawCircle(Color.White, radius = 9.dp.toPx(), center = Offset(x, size.height / 2f))
                drawCircle(
                    color = colors.primary.copy(alpha = 0.25f),
                    radius = 9.dp.toPx(),
                    center = Offset(x, size.height / 2f),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
    }
}

/** Radio mark drawn as a filled ring. */
@Composable
fun NoorRadio(selected: Boolean, modifier: Modifier = Modifier) {
    val colors = NoorDesign.colors
    Canvas(modifier.size(22.dp)) {
        drawCircle(
            color = if (selected) colors.primary else colors.textTertiary.copy(alpha = 0.5f),
            radius = size.minDimension / 2f - 1.dp.toPx(),
            style = Stroke(width = 1.6.dp.toPx()),
        )
        if (selected) {
            drawCircle(colors.primary, radius = size.minDimension / 2f - 6.dp.toPx())
        }
    }
}

// ---------------------------------------------------------------------------
// Dialogs and sheets
// ---------------------------------------------------------------------------

/** Glass alert dialog. */
@Composable
fun NoorDialog(
    onDismissRequest: () -> Unit,
    title: String? = null,
    body: (@Composable () -> Unit)? = null,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String? = null,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
) {
    val colors = NoorDesign.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GlassPane(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            tint = if (colors.isDark) colors.surfaceSecondary else colors.surface,
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (title != null) {
                    NoorText(text = title, style = NoorDesign.type.title2)
                }
                body?.invoke()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (dismissLabel != null) {
                        Box(Modifier.weight(1f)) {
                            NoorSecondaryButton(text = dismissLabel, onClick = onDismissRequest)
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        NoorPrimaryButton(
                            text = confirmLabel,
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            containerColor = if (destructive) colors.danger else Color.Unspecified,
                            contentColor = if (destructive) Color.White else Color.Unspecified,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Bottom sheet: a glass card that rises from the bottom edge with the
 * conventional grabber and a dimmed backdrop.
 */
@Composable
fun NoorBottomSheet(
    onDismissRequest: () -> Unit,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NoorDesign.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .noorPressable(role = Role.Button, onClick = onDismissRequest),
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(NoorShapes.sheet)
                    .background(
                        if (colors.isDark) colors.surfaceSecondary else colors.surface,
                    )
                    .border(
                        1.dp,
                        if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.White,
                        NoorShapes.sheet,
                    )
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .background(colors.textTertiary.copy(alpha = 0.35f), CircleShape),
                    )
                }
                if (title != null) {
                    NoorText(
                        text = title,
                        style = NoorDesign.type.title2,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                CompositionLocalProvider(LocalNoorContentColor provides colors.textPrimary) {
                    content()
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// List rows and headers
// ---------------------------------------------------------------------------

/**
 * Grouped settings row: a coloured glyph tile, title and subtitle, and a
 * trailing slot or disclosure chevron.
 */
@Composable
fun NoorListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = onClick != null,
) {
    val colors = NoorDesign.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.noorPressable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(colors.primarySoft),
                contentAlignment = Alignment.Center,
            ) {
                NoorIcon(icon, null, tint = colors.onPrimarySoft, size = 18.dp)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            NoorText(
                text = title,
                style = NoorDesign.type.body,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                NoorText(
                    text = subtitle,
                    style = NoorDesign.type.subheadline,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else if (showChevron) {
            NoorIcon(
                NoorIcons.ChevronRight,
                null,
                tint = colors.textTertiary.copy(alpha = 0.7f),
                size = 16.dp,
            )
        }
    }
}

/** Small uppercase section eyebrow with an optional trailing action. */
@Composable
fun NoorSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NoorText(
            text = title.uppercase(),
            style = NoorDesign.type.caption,
            color = NoorDesign.colors.textTertiary,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

/** Title + supporting line used at the top of a reimagined screen. */
@Composable
fun ScreenHeading(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    eyebrow: String? = null,
) {
    val colors = NoorDesign.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (eyebrow != null) {
            NoorText(
                text = eyebrow.uppercase(),
                style = NoorDesign.type.caption,
                color = colors.accent,
            )
        }
        NoorText(text = title, style = NoorDesign.type.largeTitle, color = colors.textPrimary)
        if (subtitle != null) {
            NoorText(
                text = subtitle,
                style = NoorDesign.type.subheadline,
                color = colors.textSecondary,
            )
        }
    }
}

/** Empty / informational state with a glass medallion. */
@Composable
fun NoorEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = NoorDesign.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(96.dp)
                    .background(colors.primarySoft.copy(alpha = 0.7f), CircleShape),
            )
            NoorIcon(icon, null, tint = colors.primary, size = 34.dp)
        }
        Box(Modifier.height(18.dp))
        NoorText(
            text = title,
            style = NoorDesign.type.title3,
            textAlign = TextAlign.Center,
        )
        if (description != null) {
            Box(Modifier.height(6.dp))
            NoorText(
                text = description,
                style = NoorDesign.type.subheadline,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )
        }
        if (action != null) {
            Box(Modifier.height(18.dp))
            action()
        }
    }
}
