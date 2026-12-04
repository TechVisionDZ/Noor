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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dz.techvision.noor.ui.theme.NoorDimens

/**
 * Microsoft Fluent Rounded-Square Icon Tile.
 *
 * Used across Settings, Home, Quran, Athkar, and other screens as the primary
 * container style for small interface icons. Features consistent dimensions,
 * soft corner radii, and proper internal padding.
 */
@Composable
fun FluentIconTile(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    shape: Shape = RoundedCornerShape(NoorDimens.RadiusXs),
    backgroundColor: Color = FluentTheme.colors.primaryContainer,
    tint: Color = FluentTheme.colors.onPrimaryContainer,
    border: BorderStroke? = null,
) {
    FluentSurface(
        shape = shape,
        color = backgroundColor,
        contentColor = tint,
        border = border,
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            FluentIcon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
