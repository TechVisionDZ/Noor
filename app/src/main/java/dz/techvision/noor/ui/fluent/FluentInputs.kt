package dz.techvision.noor.ui.fluent

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Text fields
// ---------------------------------------------------------------------------

@Immutable
data class FluentTextFieldColors(
    val textColor: Color,
    val cursorColor: Color,
    val containerColor: Color,
    val focusedBorderColor: Color,
    val unfocusedBorderColor: Color,
    val errorBorderColor: Color,
    val placeholderColor: Color,
    val labelColor: Color,
    val supportingColor: Color,
    val errorSupportingColor: Color,
)

object FluentTextFieldDefaults {
    @Composable
    fun colors(
        textColor: Color = FluentTheme.colors.onSurface,
        cursorColor: Color = FluentTheme.colors.primary,
        containerColor: Color = FluentTheme.colors.surfaceContainerLowest,
        focusedBorderColor: Color = FluentTheme.colors.primary,
        unfocusedBorderColor: Color = FluentTheme.colors.outline,
        errorBorderColor: Color = FluentTheme.colors.error,
        placeholderColor: Color = FluentTheme.colors.onSurfaceVariant,
        labelColor: Color = FluentTheme.colors.onSurfaceVariant,
        supportingColor: Color = FluentTheme.colors.onSurfaceVariant,
        errorSupportingColor: Color = FluentTheme.colors.error,
    ): FluentTextFieldColors = FluentTextFieldColors(
        textColor = textColor,
        cursorColor = cursorColor,
        containerColor = containerColor,
        focusedBorderColor = focusedBorderColor,
        unfocusedBorderColor = unfocusedBorderColor,
        errorBorderColor = errorBorderColor,
        placeholderColor = placeholderColor,
        labelColor = labelColor,
        supportingColor = supportingColor,
        errorSupportingColor = errorSupportingColor,
    )
}

/**
 * Fluent text field.
 *
 * A 48dp control with a 1dp stroke that turns into a 2dp accent underline-free
 * border on focus — Fluent's "outlined" treatment — built directly on
 * [BasicTextField] so no Material decoration box is involved.
 */
@Composable
fun FluentOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    supportingText: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    shape: Shape = FluentShapes.small,
    colors: FluentTextFieldColors = FluentTextFieldDefaults.colors(),
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> colors.errorBorderColor
            focused -> colors.focusedBorderColor
            else -> colors.unfocusedBorderColor
        },
        animationSpec = tween(FluentMotion.fast),
        label = "fluent_field_border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (focused || isError) 2.dp else FluentElevation.stroke,
        animationSpec = tween(FluentMotion.fast),
        label = "fluent_field_border_width",
    )

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.containerColor, shape)
                .border(borderWidth, borderColor, shape)
                .padding(horizontal = FluentSpacing.m, vertical = FluentSpacing.s)
                .defaultMinSize(minHeight = FluentSpacing.textFieldHeight - 12.dp),
        ) {
            if (label != null) {
                CompositionLocalProvider(
                    LocalFluentContentColor provides
                        if (isError) colors.errorSupportingColor else colors.labelColor,
                ) {
                    label()
                }
                Spacer(Modifier.height(FluentSpacing.xxs))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(Modifier.width(FluentSpacing.s))
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder != null) {
                        Box(Modifier.padding(top = 1.dp)) {
                            CompositionLocalProvider(LocalFluentContentColor provides colors.placeholderColor) {
                                placeholder()
                            }
                        }
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                        readOnly = readOnly,
                        textStyle = FluentTheme.typography.bodyLarge.copy(color = colors.textColor),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        visualTransformation = visualTransformation,
                        singleLine = singleLine,
                        maxLines = maxLines,
                        minLines = minLines,
                        cursorBrush = SolidColor(colors.cursorColor),
                        interactionSource = interactionSource,
                    )
                }
                if (trailingIcon != null) {
                    Spacer(Modifier.width(FluentSpacing.s))
                    trailingIcon()
                }
            }
        }
        if (supportingText != null) {
            Spacer(Modifier.height(FluentSpacing.xs))
            Box(Modifier.padding(horizontal = FluentSpacing.xs)) {
                CompositionLocalProvider(
                    LocalFluentContentColor provides
                        if (isError) colors.errorSupportingColor else colors.supportingColor,
                ) {
                    supportingText()
                }
            }
        }
    }
}

/** Filled Fluent variant of the text field, for compact forms. */
@Composable
fun FluentTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    supportingText: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    shape: Shape = FluentShapes.small,
    colors: FluentTextFieldColors = FluentTextFieldDefaults.colors(
        containerColor = FluentLightColors.surfaceContainer,
    ),
) = FluentOutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier,
    enabled = enabled,
    readOnly = readOnly,
    label = label,
    placeholder = placeholder,
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    isError = isError,
    supportingText = supportingText,
    singleLine = singleLine,
    maxLines = maxLines,
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    visualTransformation = visualTransformation,
    shape = shape,
    colors = colors,
)

/** Fluent search box: magnifier, inline clear control and IME search action. */
@Composable
fun FluentSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    onSearch: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    onTrailingIconClick: (() -> Unit)? = null,
) {
    FluentOutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        enabled = enabled,
        shape = FluentShapes.pill,
        placeholder = {
            FluentText(
                text = placeholder,
                style = FluentTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = if (leadingIcon != null) {
            { FluentIcon(leadingIcon, contentDescription = null, modifier = Modifier.size(FluentSpacing.iconSize)) }
        } else {
            null
        },
        trailingIcon = if (trailingIcon != null) {
            {
                if (onTrailingIconClick != null) {
                    FluentIconButton(onClick = onTrailingIconClick, modifier = Modifier.size(28.dp)) {
                        FluentIcon(
                            trailingIcon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    FluentIcon(trailingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
    )
}

// ---------------------------------------------------------------------------
// Selection controls
// ---------------------------------------------------------------------------

@Immutable
data class FluentSwitchColors(
    val checkedTrackColor: Color,
    val uncheckedTrackColor: Color,
    val checkedThumbColor: Color,
    val uncheckedThumbColor: Color,
    val checkedBorderColor: Color,
    val uncheckedBorderColor: Color,
)

object FluentSwitchDefaults {
    @Composable
    fun colors(
        checkedTrackColor: Color = FluentTheme.colors.primary,
        uncheckedTrackColor: Color = Color.Transparent,
        checkedThumbColor: Color = FluentTheme.colors.onPrimary,
        uncheckedThumbColor: Color = FluentTheme.colors.onSurfaceVariant,
        checkedBorderColor: Color = FluentTheme.colors.primary,
        uncheckedBorderColor: Color = FluentTheme.colors.outline,
    ): FluentSwitchColors = FluentSwitchColors(
        checkedTrackColor = checkedTrackColor,
        uncheckedTrackColor = uncheckedTrackColor,
        checkedThumbColor = checkedThumbColor,
        uncheckedThumbColor = uncheckedThumbColor,
        checkedBorderColor = checkedBorderColor,
        uncheckedBorderColor = uncheckedBorderColor,
    )
}

/**
 * Fluent toggle switch: a 40x20dp track with a sliding thumb. Drawn and
 * animated directly, so it carries no Material control underneath.
 */
@Composable
fun FluentSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: FluentSwitchColors = FluentSwitchDefaults.colors(),
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.checkedTrackColor else colors.uncheckedTrackColor,
        animationSpec = tween(FluentMotion.fast),
        label = "fluent_switch_track",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.checkedBorderColor else colors.uncheckedBorderColor,
        animationSpec = tween(FluentMotion.fast),
        label = "fluent_switch_border",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.checkedThumbColor else colors.uncheckedThumbColor,
        animationSpec = tween(FluentMotion.fast),
        label = "fluent_switch_thumb",
    )
    val offset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = tween(FluentMotion.normal, easing = FluentMotion.standard),
        label = "fluent_switch_offset",
    )
    val alpha = if (enabled) 1f else 0.45f

    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = FluentSpacing.minTouchTarget,
                minHeight = FluentSpacing.minTouchTarget,
            )
            .then(
                if (onCheckedChange != null) {
                    Modifier.fluentClickable(
                        enabled = enabled,
                        shape = FluentShapes.circle,
                        role = Role.Switch,
                        onClick = { onCheckedChange(!checked) },
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(width = 40.dp, height = 20.dp)) {
            val radius = size.height / 2f
            drawRoundRect(
                color = trackColor.copy(alpha = trackColor.alpha * alpha),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            )
            drawRoundRect(
                color = borderColor.copy(alpha = borderColor.alpha * alpha),
                topLeft = Offset(1f, 1f),
                size = Size(size.width - 2f, size.height - 2f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
                style = Stroke(width = if (checked) 1f else 2f),
            )
        }
        Box(
            modifier = Modifier
                .size(16.dp)
                .padding(start = offset - 8.dp)
                .background(thumbColor.copy(alpha = alpha), FluentShapes.circle),
        )
    }
}

/** Fluent checkbox: a 20dp rounded square that fills with the accent. */
@Composable
fun FluentCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = FluentTheme.colors
    val fill by animateColorAsState(
        targetValue = if (checked) colors.primary else Color.Transparent,
        animationSpec = tween(FluentMotion.fast),
        label = "fluent_checkbox_fill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.outline,
        animationSpec = tween(FluentMotion.fast),
        label = "fluent_checkbox_border",
    )
    val checkAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(FluentMotion.normal),
        label = "fluent_checkbox_check",
    )
    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = FluentSpacing.minTouchTarget,
                minHeight = FluentSpacing.minTouchTarget,
            )
            .then(
                if (onCheckedChange != null) {
                    Modifier.fluentClickable(
                        enabled = enabled,
                        shape = FluentShapes.circle,
                        role = Role.Checkbox,
                        onClick = { onCheckedChange(!checked) },
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val corner = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
            drawRoundRect(color = fill, cornerRadius = corner)
            drawRoundRect(
                color = borderColor,
                cornerRadius = corner,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            if (checkAlpha > 0.01f) {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width * 0.24f, size.height * 0.52f)
                    lineTo(size.width * 0.43f, size.height * 0.71f)
                    lineTo(size.width * 0.77f, size.height * 0.34f)
                }
                drawPath(
                    path = path,
                    color = colors.onPrimary.copy(alpha = checkAlpha),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}

/** Fluent radio button: concentric rings, no Material control. */
@Composable
fun FluentRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = FluentTheme.colors
    val ringColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.outline,
        animationSpec = tween(FluentMotion.fast),
        label = "fluent_radio_ring",
    )
    val dotScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(FluentMotion.normal, easing = FluentMotion.decelerate),
        label = "fluent_radio_dot",
    )
    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = FluentSpacing.minTouchTarget,
                minHeight = FluentSpacing.minTouchTarget,
            )
            .then(
                if (onClick != null) {
                    Modifier.fluentClickable(
                        enabled = enabled,
                        shape = FluentShapes.circle,
                        role = Role.RadioButton,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            drawCircle(color = ringColor, radius = size.minDimension / 2f, style = Stroke(1.5.dp.toPx()))
            if (dotScale > 0.01f) {
                drawCircle(color = ringColor, radius = (size.minDimension / 2f - 4.dp.toPx()) * dotScale)
            }
        }
    }
}

/**
 * Fluent slider: a 4dp track, accent fill and a 20dp thumb, driven by pointer
 * input that snaps to [steps] when a step count is supplied.
 */
@Composable
fun FluentSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: FluentSwitchColors = FluentSwitchDefaults.colors(),
) {
    val coerced = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val fraction = if (valueRange.endInclusive > valueRange.start) {
        (coerced - valueRange.start) / (valueRange.endInclusive - valueRange.start)
    } else {
        0f
    }

    fun snap(raw: Float): Float {
        val clamped = raw.coerceIn(valueRange.start, valueRange.endInclusive)
        if (steps <= 0) return clamped
        val stepCount = steps + 1
        val stepSize = (valueRange.endInclusive - valueRange.start) / stepCount
        val index = ((clamped - valueRange.start) / stepSize).roundToInt()
        return (valueRange.start + index * stepSize).coerceIn(valueRange.start, valueRange.endInclusive)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(FluentSpacing.minTouchTarget)
            .pointerInput(enabled, valueRange, steps) {
                if (!enabled) return@pointerInput
                fun valueAt(x: Float): Float {
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val ratio = (x / width).coerceIn(0f, 1f)
                    return valueRange.start + ratio * (valueRange.endInclusive - valueRange.start)
                }
            }
            .pointerInput(enabled, valueRange, steps) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    fun valueAt(x: Float): Float {
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val ratio = (x / width).coerceIn(0f, 1f)
                        return valueRange.start + ratio * (valueRange.endInclusive - valueRange.start)
                    }
                    onValueChange(snap(valueAt(down.position.x)))
                    var pressed = true
                    while (pressed) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            pressed = false
                        } else {
                            onValueChange(snap(valueAt(change.position.x)))
                            pressed = change.pressed
                            change.consume()
                        }
                    }
                    onValueChangeFinished?.invoke()
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val trackHeight = 4.dp.toPx()
            val centerY = size.height / 2f
            val thumbRadius = 10.dp.toPx()
            val usable = (size.width - thumbRadius * 2).coerceAtLeast(1f)
            val thumbX = thumbRadius + usable * fraction
            val trackColor = if (enabled) colors.uncheckedBorderColor else colors.uncheckedBorderColor.copy(alpha = 0.4f)
            val activeColor = if (enabled) colors.checkedTrackColor else colors.checkedTrackColor.copy(alpha = 0.4f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
                size = Size(usable, trackHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackHeight / 2f, trackHeight / 2f),
            )
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
                size = Size((usable * fraction).coerceAtLeast(0f), trackHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackHeight / 2f, trackHeight / 2f),
            )
            drawCircle(color = colors.checkedThumbColor, radius = thumbRadius * 0.72f, center = Offset(thumbX, centerY))
            drawCircle(
                color = activeColor,
                radius = thumbRadius * 0.72f,
                center = Offset(thumbX, centerY),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}

/** Compact selectable chip used for filters and segmented choices. */
@Composable
fun FluentFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    val colors = FluentTheme.colors
    val container by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerLowest,
        animationSpec = tween(FluentMotion.fast),
        label = "fluent_chip_container",
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurface,
        animationSpec = tween(FluentMotion.fast),
        label = "fluent_chip_content",
    )
    FluentSurface(
        modifier = modifier,
        shape = FluentShapes.pill,
        color = container,
        contentColor = content,
        border = androidx.compose.foundation.BorderStroke(
            FluentElevation.stroke,
            if (selected) colors.primary else colors.outlineVariant,
        ),
        onClick = onClick,
        enabled = enabled,
        role = Role.Tab,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FluentSpacing.m, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FluentSpacing.xs),
        ) {
            if (leadingIcon != null) leadingIcon()
            label()
        }
    }
}

/** Small arrow-dropdown style menu anchor content spacing. */
internal val FluentDropdownWidth = 220.dp
