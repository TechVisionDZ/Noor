package dz.techvision.noor.ui.fluent

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dz.techvision.noor.ui.theme.NoorDimens

@Immutable
data class FluentButtonColors(
    val containerColor: Color,
    val contentColor: Color,
    val disabledContainerColor: Color,
    val disabledContentColor: Color,
)

@Immutable
data class FluentButtonElevation(
    val defaultElevation: Dp = 0.dp,
    val pressedElevation: Dp = 0.dp,
    val focusedElevation: Dp = 0.dp,
    val hoveredElevation: Dp = 0.dp,
    val disabledElevation: Dp = 0.dp,
)

object FluentButtonDefaults {
    @Composable
    fun buttonColors(
        containerColor: Color = FluentTheme.colors.primary,
        contentColor: Color = FluentTheme.colors.onPrimary,
        disabledContainerColor: Color = FluentTheme.colors.surfaceContainerHigh,
        disabledContentColor: Color = FluentTheme.colors.onSurfaceVariant,
    ): FluentButtonColors = FluentButtonColors(
        containerColor = containerColor,
        contentColor = contentColor,
        disabledContainerColor = disabledContainerColor,
        disabledContentColor = disabledContentColor,
    )

    @Composable
    fun outlinedButtonColors(
        contentColor: Color = FluentTheme.colors.primary,
        containerColor: Color = Color.Transparent,
        disabledContentColor: Color = FluentTheme.colors.onSurfaceVariant,
    ): FluentButtonColors = FluentButtonColors(
        containerColor = containerColor,
        contentColor = contentColor,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = disabledContentColor,
    )

    @Composable
    fun textButtonColors(
        contentColor: Color = FluentTheme.colors.primary,
        disabledContentColor: Color = FluentTheme.colors.onSurfaceVariant,
    ): FluentButtonColors = FluentButtonColors(
        containerColor = Color.Transparent,
        contentColor = contentColor,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = disabledContentColor,
    )

    fun buttonElevation(
        defaultElevation: Dp = FluentElevation.level0,
        pressedElevation: Dp = FluentElevation.level0,
        focusedElevation: Dp = FluentElevation.level0,
        hoveredElevation: Dp = FluentElevation.level1,
        disabledElevation: Dp = FluentElevation.level0,
    ): FluentButtonElevation = FluentButtonElevation(
        defaultElevation = defaultElevation,
        pressedElevation = pressedElevation,
        focusedElevation = focusedElevation,
        hoveredElevation = hoveredElevation,
        disabledElevation = disabledElevation,
    )
}

/**
 * Fluent primary button: an accent-filled control with a tight 4dp radius,
 * a 40dp height and a state layer on press. No Material ripple is involved.
 */
@Composable
fun FluentButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = FluentShapes.small,
    colors: FluentButtonColors = FluentButtonDefaults.buttonColors(),
    elevation: FluentButtonElevation = FluentButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = FluentSpacing.l, vertical = FluentSpacing.s),
    content: @Composable RowScope.() -> Unit,
) {
    val resolved = if (enabled) {
        colors
    } else {
        colors.copy(
            containerColor = colors.disabledContainerColor,
            contentColor = colors.disabledContentColor,
        )
    }
    FluentSurface(
        modifier = modifier.heightIn(min = FluentSpacing.buttonHeight),
        shape = shape,
        color = resolved.containerColor,
        contentColor = resolved.contentColor,
        shadowElevation = if (enabled) elevation.defaultElevation else elevation.disabledElevation,
        border = border,
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

/** Secondary, outline-only Fluent button. */
@Composable
fun FluentOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = FluentShapes.small,
    colors: FluentButtonColors = FluentButtonDefaults.outlinedButtonColors(),
    border: BorderStroke? = BorderStroke(FluentElevation.stroke, FluentTheme.colors.outline),
    contentPadding: PaddingValues = PaddingValues(horizontal = FluentSpacing.l, vertical = FluentSpacing.s),
    content: @Composable RowScope.() -> Unit,
) {
    val resolved = if (enabled) {
        colors
    } else {
        colors.copy(contentColor = colors.disabledContentColor)
    }
    FluentSurface(
        modifier = modifier.heightIn(min = FluentSpacing.buttonHeight),
        shape = shape,
        color = Color.Transparent,
        contentColor = resolved.contentColor,
        border = border,
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

/** Borderless text button for tertiary actions. */
@Composable
fun FluentTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = FluentShapes.small,
    colors: FluentButtonColors = FluentButtonDefaults.textButtonColors(),
    contentPadding: PaddingValues = PaddingValues(horizontal = FluentSpacing.m, vertical = FluentSpacing.s),
    content: @Composable RowScope.() -> Unit,
) {
    val resolved = if (enabled) colors else colors.copy(contentColor = colors.disabledContentColor)
    FluentSurface(
        modifier = modifier.heightIn(min = FluentSpacing.buttonHeight),
        shape = shape,
        color = Color.Transparent,
        contentColor = resolved.contentColor,
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

/** Square icon control with a 48dp touch target and a circular state layer. */
@Composable
fun FluentIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = FluentShapes.circle,
    containerColor: Color = Color.Transparent,
    contentColor: Color = FluentTheme.colors.onSurfaceVariant,
    content: @Composable () -> Unit,
) {
    FluentSurface(
        modifier = modifier.defaultMinSize(
            minWidth = FluentSpacing.minTouchTarget,
            minHeight = FluentSpacing.minTouchTarget,
        ),
        shape = shape,
        color = containerColor,
        contentColor = if (enabled) contentColor else FluentTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
    ) {
        Box(Modifier.size(FluentSpacing.minTouchTarget), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

/** Icon button on a soft tonal fill, used for secondary emphasis. */
@Composable
fun FluentFilledTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = FluentShapes.circle,
    colors: FluentButtonColors = FluentButtonDefaults.buttonColors(
        containerColor = FluentLightColors.primaryContainer,
        contentColor = FluentLightColors.onPrimaryContainer,
        disabledContainerColor = FluentLightColors.surfaceContainerHigh,
        disabledContentColor = FluentLightColors.onSurfaceVariant,
    ),
    content: @Composable () -> Unit,
) {
    FluentIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        containerColor = if (enabled) colors.containerColor else colors.disabledContainerColor,
        contentColor = if (enabled) colors.contentColor else colors.disabledContentColor,
        content = content,
    )
}

/**
 * Full-width Fluent primary button with a text label, optional loading state.
 * Used by the redesigned screens for the main action of a page.
 */
@Composable
fun FluentPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    containerColor: Color = FluentTheme.colors.primary,
    contentColor: Color = FluentTheme.colors.onPrimary,
    testTag: String? = null,
) {
    FluentButton(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = FluentSpacing.largeButtonHeight)
            .then(if (testTag != null) Modifier.fluentTestTag(testTag) else Modifier),
        enabled = enabled && !loading,
        colors = FluentButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        if (loading) {
            FluentCircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = contentColor,
                strokeWidth = 2.dp,
            )
        } else {
            FluentText(
                text = text,
                style = FluentTheme.typography.labelLarge,
                color = contentColor,
            )
        }
    }
}

/** Secondary full-width button. */
@Composable
fun FluentSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    FluentOutlinedButton(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = FluentSpacing.largeButtonHeight)
            .then(if (testTag != null) Modifier.fluentTestTag(testTag) else Modifier),
        enabled = enabled,
    ) {
        FluentText(text = text, style = FluentTheme.typography.labelLarge)
    }
}

/** Local test-tag helper so the design system keeps a single Modifier import. */
internal fun Modifier.fluentTestTag(tag: String): Modifier = this.testTag(tag)

/** Consistent gap between a button icon and its label. */
internal val FluentButtonIconGap = 8.dp

/** Animated progress ring used while a button or screen is busy. */
@Composable
internal fun FluentButtonSpinner(color: Color) {
    val alpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(FluentMotion.normal),
        label = "fluent_button_spinner",
    )
    FluentCircularProgressIndicator(
        modifier = Modifier.size(18.dp),
        color = color.copy(alpha = alpha),
        strokeWidth = 2.dp,
    )
}

/** Shared padding for the redesigned navigation rows. */
internal val FluentRowPadding = NoorDimens.Md
