package dz.techvision.noor.ui.fluent

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Fluent empty state: a neutral icon well, a clear headline, a short
 * explanation and an optional action. No illustration, no ornament — the
 * message is the design.
 */
@Composable
fun FluentEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    action: @Composable (() -> Unit)? = null,
) {
    val colors = FluentTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(FluentSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FluentSurface(
            modifier = Modifier.size(56.dp),
            shape = FluentShapes.circle,
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurfaceVariant,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                FluentIcon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.height(FluentSpacing.l))
        FluentText(
            text = title,
            style = FluentTheme.typography.titleLarge,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        if (description != null) {
            Spacer(Modifier.height(FluentSpacing.s))
            FluentText(
                text = description,
                style = FluentTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = FluentSpacing.readingMax),
            )
        }
        if (action != null) {
            Spacer(Modifier.height(FluentSpacing.xl))
            action()
        }
    }
}

/** Fluent loading state with a label so long operations are explained. */
@Composable
fun FluentLoadingState(
    modifier: Modifier = Modifier,
    message: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(FluentSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FluentCircularProgressIndicator()
        if (message != null) {
            Spacer(Modifier.height(FluentSpacing.l))
            FluentText(
                text = message,
                style = FluentTheme.typography.bodyMedium,
                color = FluentTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Fluent error state with a retry action, never a raw exception string. */
@Composable
fun FluentErrorState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    val colors = FluentTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(FluentSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FluentSurface(
            modifier = Modifier.size(48.dp),
            shape = FluentShapes.circle,
            color = colors.errorContainer,
            contentColor = colors.onErrorContainer,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(22.dp)) {
                    val inset = 2.dp.toPx()
                    drawCircle(
                        color = colors.onErrorContainer,
                        radius = (size.minDimension / 2f) - inset,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawLine(
                        color = colors.onErrorContainer,
                        start = Offset(size.width / 2f, size.height * 0.28f),
                        end = Offset(size.width / 2f, size.height * 0.56f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = colors.onErrorContainer,
                        radius = 1.4.dp.toPx(),
                        center = Offset(size.width / 2f, size.height * 0.72f),
                    )
                }
            }
        }
        Spacer(Modifier.height(FluentSpacing.l))
        FluentText(
            text = title,
            style = FluentTheme.typography.titleMedium,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        if (message != null) {
            Spacer(Modifier.height(FluentSpacing.s))
            FluentText(
                text = message,
                style = FluentTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = FluentSpacing.readingMax),
            )
        }
        if (onRetry != null) {
            Spacer(Modifier.height(FluentSpacing.xl))
            FluentOutlinedButton(onClick = onRetry) {
                FluentText(
                    text = retryLabel ?: "Retry",
                    style = FluentTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** Section heading used by long settings and detail pages. */
@Composable
fun FluentSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FluentSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FluentText(
            text = title,
            style = FluentTheme.typography.labelLarge,
            color = FluentTheme.colors.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) trailing()
    }
}

/**
 * Fluent status pill: a compact badge used for update availability and
 * version state. Colour conveys meaning, text carries it.
 */
@Composable
fun FluentStatusPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: FluentStatusTone = FluentStatusTone.Neutral,
) {
    val colors = FluentTheme.colors
    val container: Color
    val content: Color
    when (tone) {
        FluentStatusTone.Neutral -> {
            container = colors.surfaceContainerHigh
            content = colors.onSurfaceVariant
        }
        FluentStatusTone.Success -> {
            container = colors.primaryContainer
            content = colors.onPrimaryContainer
        }
        FluentStatusTone.Warning -> {
            container = colors.tertiaryContainer
            content = colors.onTertiaryContainer
        }
        FluentStatusTone.Error -> {
            container = colors.errorContainer
            content = colors.onErrorContainer
        }
    }
    val alpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(FluentMotion.fast),
        label = "fluent_status_pill",
    )
    FluentSurface(
        modifier = modifier,
        shape = FluentShapes.pill,
        color = container.copy(alpha = container.alpha * alpha),
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FluentSpacing.s, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FluentSpacing.xs),
        ) {
            FluentText(text = text, style = FluentTheme.typography.labelSmall, color = content)
        }
    }
}

enum class FluentStatusTone { Neutral, Success, Warning, Error }

/** Convenience wrapper that keeps a column readable on wide screens. */
@Composable
fun FluentContentColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp)
            .padding(horizontal = FluentSpacing.l),
        verticalArrangement = Arrangement.spacedBy(FluentSpacing.m),
        content = content,
    )
}
