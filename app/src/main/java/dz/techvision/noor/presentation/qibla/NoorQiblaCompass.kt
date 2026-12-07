package dz.techvision.noor.presentation.qibla

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.techvision.noor.R
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIcons
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Qibla dial.
 *
 * A deep-glass face with a fine tick ring, a gold needle pointing at the
 * Kaaba bearing and a fixed notch at the top marking the direction the phone
 * is facing. The dial rotates against the live heading, so when the needle
 * lines up with the notch the device is oriented towards the Qibla.
 *
 * The rotation arithmetic is exactly the validated one (`-heading`, clockwise
 * angles from north); only the drawing is new.
 */
@Composable
fun NoorQiblaCompass(
    headingDegrees: Float,
    bearingToKaaba: Float,
    modifier: Modifier = Modifier,
    aligned: Boolean = false,
) {
    val smoothHeading by animateFloatAsState(
        targetValue = headingDegrees,
        animationSpec = tween(durationMillis = 400, easing = LinearEasing),
        label = "qibla_heading",
    )
    val colors = NoorDesign.colors
    val gold = colors.heroAccent
    val ink = colors.onHero
    val measurer = rememberTextMeasurer()
    val north = stringResource(R.string.qibla_north)
    val east = stringResource(R.string.qibla_east)
    val south = stringResource(R.string.qibla_south)
    val west = stringResource(R.string.qibla_west)
    val letterStyle = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = ink.copy(alpha = 0.72f),
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Face and fixed chrome.
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        gold.copy(alpha = if (aligned) 0.22f else 0.10f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
            drawCircle(
                color = ink.copy(alpha = 0.16f),
                radius = radius - 1.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = ink.copy(alpha = 0.09f),
                radius = radius * 0.82f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            // Fixed notch: a small gold triangle at the top edge.
            val notch = Path().apply {
                moveTo(center.x, 1.dp.toPx())
                lineTo(center.x - 5.dp.toPx(), 9.dp.toPx())
                lineTo(center.x + 5.dp.toPx(), 9.dp.toPx())
                close()
            }
            drawPath(notch, gold)
        }

        // Rotating dial.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = -smoothHeading },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                for (step in 0 until 36) {
                    val angle = step * 10f
                    val major = step % 9 == 0
                    val inner = radius * if (major) 0.82f else 0.88f
                    val outer = radius * 0.93f
                    drawLine(
                        color = if (major) gold.copy(alpha = 0.85f) else ink.copy(alpha = 0.28f),
                        start = angleOnCircle(center, radius, angle, inner),
                        end = angleOnCircle(center, radius, angle, outer),
                        strokeWidth = if (major) 2.2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Cardinal letters, riding with the dial.
                val letterRadius = radius * 0.70f
                listOf(
                    north to 0f,
                    east to 90f,
                    south to 180f,
                    west to 270f,
                ).forEach { (label, angle) ->
                    val measured = measurer.measure(label, letterStyle)
                    val p = angleOnCircle(center, radius, angle, letterRadius / radius * 1f)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            p.x - measured.size.width / 2f,
                            p.y - measured.size.height / 2f,
                        ),
                    )
                }

                // Qibla needle.
                val k = (bearingToKaaba + 360f) % 360f
                val tip = angleOnCircle(center, radius, k, radius * 0.58f)
                val base = angleOnCircle(center, radius, k, radius * 0.14f)
                val side = perpendicular(k, radius * 0.05f)

                val needle = Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(base.x + side.x, base.y + side.y)
                    lineTo(base.x - side.x, base.y - side.y)
                    close()
                }
                drawPath(
                    needle,
                    brush = Brush.linearGradient(
                        colors = listOf(gold, gold.copy(alpha = 0.55f)),
                        start = tip,
                        end = base,
                    ),
                )
                drawCircle(
                    color = if (aligned) Color.White else gold.copy(alpha = 0.9f),
                    radius = 4.dp.toPx(),
                    center = tip,
                )

                // A soft ring at the Kaaba bearing, so the direction is legible
                // even before the needle settles.
                drawArc(
                    color = gold.copy(alpha = if (aligned) 0.8f else 0.35f),
                    startAngle = k - 12f,
                    sweepAngle = 24f,
                    useCenter = false,
                    topLeft = Offset(
                        center.x - radius * 0.93f,
                        center.y - radius * 0.93f,
                    ),
                    size = Size(radius * 1.86f, radius * 1.86f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Fixed hub: the Kaaba mark.
        Box(
            Modifier
                .size(58.dp)
                .graphicsLayer { },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(colors.heroBottom, size.minDimension / 2f)
                drawCircle(
                    color = gold.copy(alpha = 0.55f),
                    radius = size.minDimension / 2f - 0.5.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            NoorIcon(
                icon = NoorIcons.Kaaba,
                contentDescription = null,
                tint = gold,
                size = 24.dp,
            )
        }
    }
}

/** Point on a circle at [angleDegrees] clockwise from the top. */
private fun angleOnCircle(
    center: Offset,
    radius: Float,
    angleDegrees: Float,
    fraction: Float,
): Offset {
    val rad = Math.toRadians(angleDegrees.toDouble())
    val vx = sin(rad) * radius * fraction
    val vy = -cos(rad) * radius * fraction
    return Offset(center.x + vx.toFloat(), center.y + vy.toFloat())
}

/** Small perpendicular offset used to give the needle its width. */
private fun perpendicular(angleDegrees: Float, magnitude: Float): Offset {
    val rad = Math.toRadians(angleDegrees.toDouble())
    return Offset((-cos(rad) * magnitude).toFloat(), (-sin(rad) * magnitude).toFloat())
}
