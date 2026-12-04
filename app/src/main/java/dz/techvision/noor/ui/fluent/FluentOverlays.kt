package dz.techvision.noor.ui.fluent

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay

/**
 * Fluent dialog surface. The caller supplies the content and is responsible for
 * the buttons, which is what the alert dialog composes on top of.
 */
@Composable
fun FluentDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        FluentSurface(
            modifier = modifier.widthIn(min = 280.dp, max = 520.dp),
            shape = FluentShapes.large,
            color = FluentTheme.colors.surfaceContainerLowest,
            contentColor = FluentTheme.colors.onSurface,
            shadowElevation = FluentElevation.level4,
            border = BorderStroke(FluentElevation.stroke, FluentTheme.colors.outlineVariant),
            content = content,
        )
    }
}

/**
 * Fluent alert dialog: title, body and an action row with a filled primary
 * confirmation and a text dismissal, matching Fluent's task-dialog layout.
 */
@Composable
fun FluentAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
) {
    FluentDialog(onDismissRequest = onDismissRequest, modifier = modifier) {
        Column(modifier = Modifier.padding(FluentSpacing.xl)) {
            if (icon != null) {
                Box(Modifier.padding(bottom = FluentSpacing.m)) { icon() }
            }
            if (title != null) {
                FluentSurface(
                    color = Color.Transparent,
                    contentColor = FluentTheme.colors.onSurface,
                    content = title,
                )
            }
            if (text != null) {
                Spacer(Modifier.height(FluentSpacing.m))
                FluentSurface(
                    color = Color.Transparent,
                    contentColor = FluentTheme.colors.onSurfaceVariant,
                    content = text,
                )
            }
            Spacer(Modifier.height(FluentSpacing.xl))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FluentSpacing.s, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (dismissButton != null) dismissButton()
                confirmButton()
            }
        }
    }
}

/**
 * Sheet state, kept deliberately small: the bottom sheet is either presented or
 * not. Progress gestures are not part of the design, so drag-to-dismiss is
 * represented by the scrim and the explicit close affordance.
 */
class FluentSheetState internal constructor() {
    internal var visible by mutableStateOf(false)
        private set

    val isVisible: Boolean get() = visible

    suspend fun show() {
        visible = true
    }

    suspend fun hide() {
        visible = false
    }

    internal fun dismissNow() {
        visible = false
    }
}

@Composable
fun rememberFluentBottomSheetState(): FluentSheetState {
    val state = remember { FluentSheetState() }
    LaunchedEffect(Unit) { state.show() }
    return state
}

/**
 * Fluent bottom sheet: a layered panel anchored to the bottom edge with a
 * drag handle, presented over a scrim.
 */
@Composable
fun FluentBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: FluentSheetState = rememberFluentBottomSheetState(),
    containerColor: Color = FluentTheme.colors.surfaceContainerLowest,
    contentColor: Color = FluentTheme.colors.onSurface,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!sheetState.isVisible) return
    Dialog(
        onDismissRequest = {
            sheetState.dismissNow()
            onDismissRequest()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 72.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            FluentSurface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                color = containerColor,
                contentColor = contentColor,
                shadowElevation = FluentElevation.level4,
                border = BorderStroke(FluentElevation.stroke, FluentTheme.colors.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(FluentSpacing.l)) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(32.dp)
                            .height(4.dp)
                            .then(
                                Modifier.background(
                                    FluentTheme.colors.outline,
                                    FluentShapes.pill,
                                ),
                            ),
                    )
                    Spacer(Modifier.height(FluentSpacing.m))
                    content()
                }
            }
        }
    }
}

/** Fluent determinate linear progress bar. */
@Composable
fun FluentProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = FluentTheme.colors.primary,
    trackColor: Color = FluentTheme.colors.surfaceContainerHighest,
) {
    val value = progress().coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = radius, size = size)
        if (value > 0f) {
            drawRoundRect(
                color = color,
                size = Size(size.width * value, size.height),
                cornerRadius = radius,
            )
        }
    }
}

/** Fluent indeterminate linear progress indicator. */
@Composable
fun FluentProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = FluentTheme.colors.primary,
    trackColor: Color = FluentTheme.colors.surfaceContainerHighest,
) {
    val transition = rememberInfiniteTransition(label = "fluent_linear_progress")
    val position by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "fluent_linear_progress_position",
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = radius, size = size)
        val barWidth = size.width * 0.34f
        val start = ((size.width + barWidth) * position) - barWidth
        drawRoundRect(
            color = color,
            topLeft = Offset(start.coerceIn(0f, size.width), 0f),
            size = Size(barWidth.coerceAtMost(size.width - start), size.height),
            cornerRadius = radius,
        )
    }
}

/**
 * Fluent circular progress indicator; determinate when [progress] is supplied,
 * otherwise an endless accent arc.
 */
@Composable
fun FluentCircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = FluentTheme.colors.primary,
    strokeWidth: Dp = 3.dp,
    trackColor: Color = FluentTheme.colors.surfaceContainerHighest,
    progress: (() -> Float)? = null,
) {
    if (progress != null) {
        val value = progress().coerceIn(0f, 1f)
        Canvas(modifier = modifier.size(40.dp)) {
            val stroke = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * value,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        return
    }
    val transition = rememberInfiniteTransition(label = "fluent_circular_progress")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "fluent_circular_rotation",
    )
    val sweep by transition.animateFloat(
        initialValue = 40f,
        targetValue = 300f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "fluent_circular_sweep",
    )
    Canvas(modifier = modifier.size(40.dp)) {
        val stroke = strokeWidth.toPx()
        drawArc(
            color = trackColor.copy(alpha = 0.5f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = rotation,
            sweepAngle = sweep,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

/** Fluent hairline divider. */
@Composable
fun FluentDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = FluentElevation.stroke,
    color: Color = FluentTheme.colors.outlineVariant,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color),
    )
}

/**
 * Fluent list row: optional leading visual, headline, supporting line and
 * trailing content, with a state layer when it is interactive.
 */
@Composable
fun FluentListItem(
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    overlineContent: @Composable (() -> Unit)? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    FluentSurface(
        modifier = modifier.fillMaxWidth(),
        shape = FluentShapes.medium,
        color = Color.Transparent,
        contentColor = FluentTheme.colors.onSurface,
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = FluentSpacing.listItemMinHeight)
                .padding(horizontal = FluentSpacing.m, vertical = FluentSpacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FluentSpacing.m),
        ) {
            if (leadingContent != null) leadingContent()
            Column(modifier = Modifier.weight(1f)) {
                if (overlineContent != null) {
                    FluentSurface(color = Color.Transparent, contentColor = FluentTheme.colors.onSurfaceVariant) {
                        overlineContent()
                    }
                }
                headlineContent()
                if (supportingContent != null) {
                    Spacer(Modifier.height(2.dp))
                    FluentSurface(color = Color.Transparent, contentColor = FluentTheme.colors.onSurfaceVariant) {
                        supportingContent()
                    }
                }
            }
            if (trailingContent != null) trailingContent()
        }
    }
}

/** Fluent contextual menu. */
@Composable
fun FluentDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    Popup(
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        FluentSurface(
            modifier = modifier.widthIn(min = 180.dp, max = 320.dp),
            shape = FluentShapes.medium,
            color = FluentTheme.colors.surfaceContainerLowest,
            contentColor = FluentTheme.colors.onSurface,
            shadowElevation = FluentElevation.level3,
            border = BorderStroke(FluentElevation.stroke, FluentTheme.colors.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(vertical = FluentSpacing.xs)) { content() }
        }
    }
}

/** One item inside a Fluent contextual menu. */
@Composable
fun FluentDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    FluentSurface(
        modifier = modifier.fillMaxWidth(),
        shape = FluentShapes.small,
        color = Color.Transparent,
        contentColor = FluentTheme.colors.onSurface,
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = FluentSpacing.minTouchTarget)
                .padding(horizontal = FluentSpacing.m, vertical = FluentSpacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FluentSpacing.m),
        ) {
            if (leadingIcon != null) leadingIcon()
            FluentText(text = text, style = FluentTheme.typography.bodyMedium)
        }
    }
}

/** Message model for the Fluent snackbar host. */
data class FluentSnackbarMessage(val id: Long, val message: String)

/** Minimal snackbar host state. */
class FluentSnackbarHostState {
    internal val messages = mutableStateListOf<FluentSnackbarMessage>()
    private var counter = 0L

    suspend fun showSnackbar(message: String) {
        counter += 1
        messages.add(FluentSnackbarMessage(counter, message))
    }

    internal fun dismiss(id: Long) {
        messages.removeAll { it.id == id }
    }
}

@Composable
fun rememberFluentSnackbarHostState(): FluentSnackbarHostState =
    remember { FluentSnackbarHostState() }

/**
 * Fluent snackbar host: a single compact bar, auto-dismissed, with an accent
 * left edge instead of a full-width tint.
 */
@Composable
fun FluentSnackbarHost(hostState: FluentSnackbarHostState, modifier: Modifier = Modifier) {
    val message = hostState.messages.lastOrNull() ?: return
    LaunchedEffect(message.id) {
        delay(4200)
        hostState.dismiss(message.id)
    }
    FluentSurface(
        modifier = modifier.padding(horizontal = FluentSpacing.l).widthIn(max = 480.dp),
        shape = FluentShapes.medium,
        color = FluentTheme.colors.inverseSurface,
        contentColor = FluentTheme.colors.inverseOnSurface,
        shadowElevation = FluentElevation.level3,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FluentSpacing.m, vertical = FluentSpacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(20.dp)
                    .background(FluentTheme.colors.primary, FluentShapes.pill),
            )
            Spacer(Modifier.width(FluentSpacing.m))
            FluentText(
                text = message.message,
                style = FluentTheme.typography.bodyMedium,
                color = FluentTheme.colors.inverseOnSurface,
            )
        }
    }
}
