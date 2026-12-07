package dz.techvision.noor.ui.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Layered aurora background.
 *
 * Three soft, widely spaced colour fields (emerald, gold, sea-glass) sit under
 * the interface and are blurred into each other, so translucent panes always
 * have something living behind them. The fields are static — no animation, no
 * repaint cost — and a hairline geometric lattice adds the Islamic texture at
 * an opacity that never competes with text.
 */
@Composable
fun NoorAuroraBackground(
    modifier: Modifier = Modifier,
    showLattice: Boolean = true,
) {
    val colors = NoorDesign.colors
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.background),
        )

        Box(
            Modifier
                .size(420.dp)
                .offset(x = (-140).dp, y = (-160).dp)
                .blur(90.dp)
                .background(
                    Brush.radialGradient(listOf(colors.auroraOne, Color.Transparent)),
                    RoundedCornerShape(percent = 50),
                ),
        )
        Box(
            Modifier
                .fillMaxSize()
                .offset(x = 120.dp, y = 40.dp)
                .blur(110.dp)
                .background(
                    Brush.radialGradient(
                        listOf(colors.auroraTwo, colors.auroraThree, Color.Transparent),
                    ),
                    RoundedCornerShape(percent = 50),
                ),
        )
        Box(
            Modifier
                .size(360.dp)
                .offset(x = (-90).dp, y = 430.dp)
                .blur(100.dp)
                .background(
                    Brush.radialGradient(listOf(colors.auroraThree, Color.Transparent)),
                    RoundedCornerShape(percent = 50),
                ),
        )

        if (showLattice) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val spacing = 54.dp.toPx()
                        val dot = 1.1.dp.toPx()
                        val ink = colors.lattice
                        onDrawBehind {
                            var y = spacing / 2f
                            while (y < size.height) {
                                var x = spacing / 2f
                                while (x < size.width) {
                                    drawCircle(ink, dot, Offset(x, y))
                                    drawCircle(
                                        ink.copy(alpha = ink.alpha * 0.55f),
                                        dot * 2.4f,
                                        Offset(x, y),
                                        style = Stroke(width = 0.7.dp.toPx()),
                                    )
                                    x += spacing
                                }
                                y += spacing
                            }
                        }
                    },
            )
        }
    }
}

/**
 * Press treatment shared by every interactive Noor surface: a gentle scale
 * down and a wash of the content colour, never a Material ripple.
 */
@Composable
fun Modifier.noorPressable(
    enabled: Boolean = true,
    role: Role? = null,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.975f else 1f,
        animationSpec = tween(NoorMotion.quick, easing = NoorMotion.emphasis),
        label = "noor_press_scale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
}

/**
 * Glass pane: the signature surface of the design.
 *
 * A translucent gradient (bright at the top-left, settling at the bottom),
 * a hairline highlight border, a soft colour-matched shadow and — on API 31+
 * devices — a fine blur of the pane's own sheen. Text colours are provided
 * automatically so nested content always stays legible.
 */
@Composable
fun GlassPane(
    modifier: Modifier = Modifier,
    shape: Shape = NoorShapes.card,
    tint: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    elevated: Boolean = true,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = NoorDesign.colors
    val fill = if (tint == Color.Unspecified) colors.glassTint else tint
    val edge = if (borderColor == Color.Unspecified) colors.glassBorder else borderColor
    val paneShape = shape

    Box(
        modifier = modifier
            .then(
                if (elevated) {
                    Modifier.shadow(
                        elevation = 22.dp,
                        shape = paneShape,
                        clip = false,
                        ambientColor = colors.glassShadow,
                        spotColor = colors.glassShadow,
                    )
                } else {
                    Modifier
                },
            )
            .clip(paneShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        fill.copy(alpha = (fill.alpha * 1.18f).coerceAtMost(1f)),
                        fill.copy(alpha = fill.alpha * 0.82f),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        edge,
                        edge.copy(alpha = edge.alpha * 0.35f),
                        edge.copy(alpha = edge.alpha * 0.8f),
                    ),
                ),
                shape = paneShape,
            )
            .then(
                if (onClick != null) {
                    Modifier.noorPressable(
                        role = Role.Button,
                        onClickLabel = onClickLabel,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        CompositionLocalProvider(LocalNoorContentColor provides colors.textPrimary) {
            content()
        }
    }
}

/**
 * Emerald hero pane: the one fully saturated surface per screen. Used for the
 * next-prayer moment, onboarding and the Qibla dial. Defaults to the on-hero
 * foreground, which is contrast-checked against the whole gradient.
 */
@Composable
fun HeroPane(
    modifier: Modifier = Modifier,
    shape: Shape = NoorShapes.pane,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = NoorDesign.colors
    Box(
        modifier = modifier
            .shadow(
                elevation = 28.dp,
                shape = shape,
                clip = false,
                ambientColor = colors.heroBottom.copy(alpha = 0.45f),
                spotColor = colors.heroBottom.copy(alpha = 0.35f),
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.heroTop,
                        colors.heroMiddle,
                        colors.heroBottom,
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        colors.heroAccent.copy(alpha = 0.45f),
                        Color.Transparent,
                    ),
                ),
                shape = shape,
            )
            .then(
                if (onClick != null) {
                    Modifier.noorPressable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            ),
    ) {
        // Warm glow in the upper third, as if the pane were lit from within.
        Box(
            Modifier
                .matchParentSize()
                .drawWithCache {
                    val glow = Brush.radialGradient(
                        colors = listOf(colors.heroAccent.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.08f),
                        radius = size.minDimension * 0.95f,
                    )
                    onDrawBehind { drawRect(glow) }
                },
        )
        CompositionLocalProvider(LocalNoorContentColor provides colors.onHero) {
            content()
        }
    }
}

/** Hairline separator that survives on both glass and solid surfaces. */
@Composable
fun NoorDivider(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    val colors = NoorDesign.colors
    Box(
        modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(if (color == Color.Unspecified) colors.separator else color),
    )
}

/** Small gold diamond rule used to close a composition. */
@Composable
fun OrnamentalRule(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    accent: Color = Color.Unspecified,
) {
    val colors = NoorDesign.colors
    val line = if (color == Color.Unspecified) colors.textTertiary else color
    val dot = if (accent == Color.Unspecified) colors.accent else accent
    Box(
        modifier = modifier.drawWithCache {
            val y = size.height / 2f
            val diamond = 5.dp.toPx()
            val gap = diamond + 9.dp.toPx()
            val glow = Brush.radialGradient(
                colors = listOf(dot.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(size.width / 2f, y),
                radius = diamond * 5f,
            )
            onDrawBehind {
                drawRect(glow)
                drawLine(
                    line.copy(alpha = 0.35f),
                    Offset(0f, y),
                    Offset(size.width / 2f - gap, y),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    line.copy(alpha = 0.35f),
                    Offset(size.width / 2f + gap, y),
                    Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                )
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width / 2f, y - diamond)
                    lineTo(size.width / 2f + diamond, y)
                    lineTo(size.width / 2f, y + diamond)
                    lineTo(size.width / 2f - diamond, y)
                    close()
                }
                drawPath(path, dot)
            }
        },
    )
}

/** Ambient glow behind a dial or a focal control. */
@Composable
fun RadialGlow(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    alpha: Float = 0.28f,
) {
    val colors = NoorDesign.colors
    val tint = if (color == Color.Unspecified) colors.primary else color
    Box(
        modifier
            .blur(28.dp)
            .background(
                Brush.radialGradient(
                    listOf(tint.copy(alpha = alpha), Color.Transparent),
                ),
                RoundedCornerShape(percent = 50),
            ),
    )
}

/** Vertical content spacer alias that keeps screens readable. */
@Composable
fun VSpace(size: Dp) {
    Box(Modifier.size(width = 1.dp, height = size))
}

/** Horizontal content spacer alias. */
@Composable
fun HSpace(size: Dp) {
    Box(Modifier.size(width = size, height = 1.dp))
}

/** Align helper for decorative content. */
internal val DecorativeAlignment = Alignment.Center
