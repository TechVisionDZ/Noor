package dz.techvision.noor.ui.fluent

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Adds a Fluent state layer (pressed wash) to any clickable surface.
 *
 * Material's ripple is deliberately not used: Fluent communicates interaction
 * through an overlay tint on the control itself. The overlay is animated over
 * a fast token and drawn on top of the content, never behind it.
 */
@Composable
fun Modifier.fluentClickable(
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    role: Role? = null,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val overlayAlpha by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.08f else 0f,
        animationSpec = tween(FluentMotion.fast, easing = FluentMotion.standard),
        label = "fluent_state_layer",
    )
    val overlayColor = FluentTheme.colors.onSurface
    return this
        .clip(shape)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
        .drawWithContent {
            drawContent()
            if (overlayAlpha > 0.001f) {
                drawRect(
                    color = overlayColor.copy(alpha = overlayAlpha),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                )
            }
        }
}

/**
 * Fluent surface: a filled layer with a rounded corner, an optional hairline
 * stroke and an optional shallow shadow.
 */
@Composable
fun FluentSurface(
    modifier: Modifier = Modifier,
    shape: Shape = FluentShapes.medium,
    color: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    role: Role? = null,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val resolvedColor = when {
        color != Color.Unspecified -> color
        tonalElevation > 0.dp -> colors.surfaceContainerLow
        else -> colors.surface
    }
    val resolvedContent = when {
        contentColor != Color.Unspecified -> contentColor
        else -> colors.contentColorFor(resolvedColor)
    }

    Box(
        modifier = modifier
            .then(if (shadowElevation > 0.dp) Modifier.shadow(shadowElevation, shape, clip = false) else Modifier)
            .clip(shape)
            .background(resolvedColor)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .then(
                if (onClick != null) {
                    Modifier.fluentClickable(enabled = enabled, shape = shape, role = role, onClick = onClick)
                } else {
                    Modifier
                },
            ),
    ) {
        CompositionLocalProvider(LocalFluentContentColor provides resolvedContent) {
            content()
        }
    }
}

/**
 * Fluent card: the standard content container. Solid layer fill, hairline
 * stroke, 12dp corners and a 2dp lift only when the card is interactive.
 */
@Composable
fun FluentCard(
    modifier: Modifier = Modifier,
    shape: Shape = FluentShapes.large,
    colors: FluentCardColors = FluentCardDefaults.cardColors(),
    elevation: FluentCardElevation = FluentCardDefaults.cardElevation(),
    border: BorderStroke? = FluentCardDefaults.border(),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    FluentSurface(
        modifier = modifier,
        shape = shape,
        color = colors.containerColor,
        contentColor = colors.contentColor,
        shadowElevation = elevation.defaultElevation,
        border = border,
        onClick = onClick,
        enabled = enabled,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (contentPadding != null) Modifier.padding(contentPadding) else Modifier),
        ) {
            content()
        }
    }
}

@Immutable
data class FluentCardColors(
    val containerColor: Color,
    val contentColor: Color,
    val disabledContainerColor: Color,
    val disabledContentColor: Color,
)

@Immutable
data class FluentCardElevation(
    val defaultElevation: Dp = 0.dp,
    val pressedElevation: Dp = 0.dp,
    val focusedElevation: Dp = 0.dp,
    val hoveredElevation: Dp = 0.dp,
    val draggedElevation: Dp = 0.dp,
    val disabledElevation: Dp = 0.dp,
)

object FluentCardDefaults {
    @Composable
    fun cardColors(
        containerColor: Color = FluentTheme.colors.surfaceContainerLowest,
        contentColor: Color = FluentTheme.colors.onSurface,
        disabledContainerColor: Color = FluentTheme.colors.surfaceContainerHigh,
        disabledContentColor: Color = FluentTheme.colors.onSurfaceVariant,
    ): FluentCardColors = FluentCardColors(
        containerColor = containerColor,
        contentColor = contentColor,
        disabledContainerColor = disabledContainerColor,
        disabledContentColor = disabledContentColor,
    )

    fun cardElevation(
        defaultElevation: Dp = FluentElevation.level0,
        pressedElevation: Dp = FluentElevation.level0,
        focusedElevation: Dp = FluentElevation.level0,
        hoveredElevation: Dp = FluentElevation.level1,
        draggedElevation: Dp = FluentElevation.level2,
        disabledElevation: Dp = FluentElevation.level0,
    ): FluentCardElevation = FluentCardElevation(
        defaultElevation = defaultElevation,
        pressedElevation = pressedElevation,
        focusedElevation = focusedElevation,
        hoveredElevation = hoveredElevation,
        draggedElevation = draggedElevation,
        disabledElevation = disabledElevation,
    )

    @Composable
    fun border(
        width: Dp = FluentElevation.stroke,
        color: Color = FluentTheme.colors.outlineVariant,
    ): BorderStroke = BorderStroke(width, color)
}

/** Rounded shape helper for the few places that need a concrete corner radius. */
internal fun fluentShape(radius: Dp): Shape = RoundedCornerShape(radius)
