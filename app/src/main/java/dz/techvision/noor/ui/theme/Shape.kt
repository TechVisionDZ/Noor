package dz.techvision.noor.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Shape scale.
 *
 * Fluent uses tight radii: 4dp for controls and chips, 8dp for grouped
 * containers and 12dp for page-level cards. Anything larger starts to read as
 * Material rather than Fluent, so the scale stops at 16dp.
 */
object NoorShapes {
    val extraSmall: Shape = RoundedCornerShape(2.dp)
    val small: Shape = RoundedCornerShape(4.dp)
    val medium: Shape = RoundedCornerShape(8.dp)
    val large: Shape = RoundedCornerShape(12.dp)
    val extraLarge: Shape = RoundedCornerShape(16.dp)
    val circle: Shape = RoundedCornerShape(percent = 50)
}
