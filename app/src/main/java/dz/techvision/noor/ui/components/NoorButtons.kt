package dz.techvision.noor.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dz.techvision.noor.ui.theme.NoorDimens
import dz.techvision.noor.ui.fluent.*

private val noorButtonShape: Shape = NoorGlassShapes.Medium

/**
 * Primary action button — deep brand blue with a white label, on the shared
 * tall rounded silhouette.
 *
 * [containerColor]/[contentColor] default to the current theme, so existing
 * call sites are unaffected. They exist for the few places that sit on a dark
 * surface (onboarding) and need an inverted treatment.
 */
@Composable
fun NoorPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    testTag: String? = null,
    containerColor: Color = FluentTheme.colors.primary,
    contentColor: Color = FluentTheme.colors.onPrimary,
) {
    FluentButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(NoorDimens.ButtonHeight)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        enabled = enabled && !loading,
        shape = noorButtonShape,
        elevation = FluentButtonDefaults.buttonElevation(
            defaultElevation = NoorDimens.ElMd,
            pressedElevation = NoorDimens.ElSm,
        ),
        colors = FluentButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = FluentTheme.colors.onSurface.copy(alpha = 0.12f),
            disabledContentColor = FluentTheme.colors.onSurface.copy(alpha = 0.38f),
        ),
    ) {
        if (loading) {
            FluentCircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.dp,
            )
        } else {
            FluentText(text = text, style = FluentTheme.typography.labelLarge)
        }
    }
}

/**
 * Secondary action button — outlined with the primary color.
 */
@Composable
fun NoorSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    FluentOutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(NoorDimens.ButtonHeight)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        enabled = enabled,
        shape = noorButtonShape,
        border = BorderStroke(1.dp, FluentTheme.colors.outline),
        colors = FluentButtonDefaults.outlinedButtonColors(
            contentColor = FluentTheme.colors.primary,
        ),
    ) {
        FluentText(text = text, style = FluentTheme.typography.labelLarge)
    }
}
