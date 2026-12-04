package dz.techvision.noor.ui.fluent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dz.techvision.noor.ui.theme.NoorDimens

/**
 * Microsoft Fluent Rounded-Square Number Tile for Quran Surahs and Ayahs.
 *
 * Replaces circular number badges with a clean rounded-square container that
 * ensures complete number visibility, perfect horizontal and vertical centering
 * for both single-digit and multi-digit numbers (1 to 114), and correct RTL/LTR
 * behavior without clipping or overflow.
 */
@Composable
fun FluentSurahNumberBadge(
    number: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    isCurrent: Boolean = false,
    shape: Shape = RoundedCornerShape(NoorDimens.RadiusXs),
    backgroundColor: Color = if (isCurrent) FluentTheme.colors.primary else FluentTheme.colors.primaryContainer.copy(alpha = 0.72f),
    contentColor: Color = if (isCurrent) FluentTheme.colors.onPrimary else FluentTheme.colors.onPrimaryContainer,
    border: BorderStroke? = BorderStroke(1.dp, FluentTheme.colors.primary.copy(alpha = 0.45f)),
) {
    FluentSurface(
        shape = shape,
        color = backgroundColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            FluentText(
                text = number.toString(),
                style = FluentTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr),
                color = contentColor,
                textAlign = TextAlign.Center,
            )
        }
    }
}
