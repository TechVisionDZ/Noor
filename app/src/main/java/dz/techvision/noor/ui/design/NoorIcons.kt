package dz.techvision.noor.ui.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * The Noor icon family.
 *
 * One hand-tuned geometric set on a 24-unit grid: 1.7-unit rounded strokes,
 * open counters and a single optical weight. Drawn as vector paths rather than
 * imported from a third-party pack, so navigation, actions and section marks
 * share exactly the same voice as the type and the glass surfaces.
 */
object NoorIcons {

    private fun icon(name: String, path: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = PathParser().parsePathString(path).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()

    private fun solidIcon(name: String, path: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = PathParser().parsePathString(path).toNodes(),
                fill = SolidColor(Color.Black),
            )
        }.build()

    /** Reliable full circle sub-path: two half arcs of [r] around ([cx], [cy]). */
    private fun circle(cx: Float, cy: Float, r: Float): String {
        val left = cx - r
        val diameter = r * 2
        return "M$left $cy a$r $r 0 1 0 $diameter 0 a$r $r 0 1 0 -$diameter 0"
    }

    // Navigation -------------------------------------------------------------

    val Home = icon(
        "NoorHome",
        "M4 10.7 L12 3.9 L20 10.7 V19.1 A1.9 1.9 0 0 1 18.1 21 H14.9 V14.6 H9.1 V21 H5.9 " +
            "A1.9 1.9 0 0 1 4 19.1 Z",
    )

    val Book = icon(
        "NoorBook",
        "M12 6.7 C10.3 5.1 7.9 4.4 4.6 4.6 V18.6 C7.9 18.4 10.3 19.1 12 20.6 " +
            "C13.7 19.1 16.1 18.4 19.4 18.6 V4.6 C16.1 4.4 13.7 5.1 12 6.7 Z " +
            "M12 6.7 V20.6",
    )

    val Sparkle = icon(
        "NoorSparkle",
        "M12 3.4 L13.9 9.2 L19.7 11.1 L13.9 13 L12 18.8 L10.1 13 L4.3 11.1 L10.1 9.2 Z",
    )

    val Compass = icon(
        "NoorCompass",
        circle(12f, 12f, 9f) + " M15.6 8.4 L13.4 13.4 L8.4 15.6 L10.6 10.6 Z",
    )

    val Settings = icon(
        "NoorSettings",
        "M4 8 H20 M4 16 H20 " + circle(9.4f, 8f, 2.2f) + " " + circle(15.6f, 16f, 2.2f),
    )

    // Actions ----------------------------------------------------------------

    val Search = icon(
        "NoorSearch",
        circle(11f, 11f, 6.8f) + " M16.1 16.1 L20.6 20.6",
    )

    val Bookmark = icon(
        "NoorBookmark",
        "M6.6 4.6 H17.4 V20.4 L12 16.7 L6.6 20.4 Z",
    )

    val BookmarkFilled = solidIcon(
        "NoorBookmarkFilled",
        "M6.6 4.6 H17.4 V20.4 L12 16.7 L6.6 20.4 Z",
    )

    val Play = solidIcon(
        "NoorPlay",
        "M8.2 5.4 L19 12 L8.2 18.6 Z",
    )

    val Pause = solidIcon(
        "NoorPause",
        "M8 5.2 H10.6 V18.8 H8 Z M13.4 5.2 H16 V18.8 H13.4 Z",
    )

    val Next = icon(
        "NoorNext",
        "M6.4 5.8 L14.4 12 L6.4 18.2 Z M17.8 5.6 V18.4",
    )

    val Previous = icon(
        "NoorPrevious",
        "M17.6 5.8 L9.6 12 L17.6 18.2 Z M6.2 5.6 V18.4",
    )

    val Repeat = icon(
        "NoorRepeat",
        "M6 8.2 H16.4 A3.6 3.6 0 0 1 20 11.8 M18 5.6 L20.6 8.2 L18 10.8 " +
            "M18 15.8 H7.6 A3.6 3.6 0 0 1 4 12.2 M6 18.4 L3.4 15.8 L6 13.2",
    )

    val Back = icon("NoorBack", "M15 4.8 L7.8 12 L15 19.2")

    val ChevronRight = icon("NoorChevronRight", "M9.4 4.8 L16.6 12 L9.4 19.2")

    val ChevronDown = icon("NoorChevronDown", "M4.8 9.4 L12 16.6 L19.2 9.4")

    val Close = icon("NoorClose", "M6.2 6.2 L17.8 17.8 M17.8 6.2 L6.2 17.8")

    val Check = icon("NoorCheck", "M5 12.6 L9.8 17.4 L19 7.6")

    val CheckCircle = icon(
        "NoorCheckCircle",
        circle(12f, 12f, 9f) + " M8.2 12.4 L11 15.2 L16 9.8",
    )

    val Alert = icon(
        "NoorAlert",
        "M12 3.7 L21 19.4 H3 Z M12 9.6 V14.4 M12 17.1 V17.5",
    )

    val Location = icon(
        "NoorLocation",
        "M12 20.8 C12 20.8 19 14.7 19 9.6 A7 7 0 1 0 5 9.6 C5 14.7 12 20.8 12 20.8 Z " +
            circle(12f, 9.6f, 2.4f),
    )

    val Refresh = icon(
        "NoorRefresh",
        "M19.6 12 A7.6 7.6 0 1 1 17.1 6.4 M17.4 3.2 V7 H13.6",
    )

    val Minus = icon("NoorMinus", "M5.2 12 H18.8")

    val Plus = icon("NoorPlus", "M12 5.2 V18.8 M5.2 12 H18.8")

    val Share = icon(
        "NoorShare",
        "M12 15.6 V4 M8.2 7.8 L12 4 L15.8 7.8 M5.4 13.6 V19.2 " +
            "A1.8 1.8 0 0 0 7.2 21 H16.8 A1.8 1.8 0 0 0 18.6 19.2 V13.6",
    )

    val Info = icon(
        "NoorInfo",
        circle(12f, 12f, 9f) + " M12 10.6 V16.6 M12 7.7 V8.1",
    )

    val Shield = icon(
        "NoorShield",
        "M12 3.2 L19.4 6 V11.4 C19.4 16.3 16.2 19.5 12 20.9 " +
            "C7.8 19.5 4.6 16.3 4.6 11.4 V6 Z",
    )

    val Bell = icon(
        "NoorBell",
        "M12 3.4 A5.6 5.6 0 0 1 17.6 9 V13.2 L19.3 16.3 H4.7 L6.4 13.2 V9 " +
            "A5.6 5.6 0 0 1 12 3.4 Z M10 19.3 A2.1 2.1 0 0 0 14 19.3",
    )

    val Palette = icon(
        "NoorPalette",
        "M12 3.5 A8.5 8.5 0 1 0 12 20.5 C13.4 20.5 13.9 19.6 13.9 18.6 " +
            "C13.9 16.9 15.1 16.2 16.5 16.2 H18.1 C19.7 16.2 21 14.9 21 13.3 " +
            "C21 7.9 17 3.5 12 3.5 Z",
    )

    val Globe = icon(
        "NoorGlobe",
        circle(12f, 12f, 9f) + " M3.2 12 H20.8 " +
            "M12 3.2 C9.4 6 8.4 9 8.4 12 C8.4 15 9.4 18 12 20.8 " +
            "C14.6 18 15.6 15 15.6 12 C15.6 9 14.6 6 12 3.2 Z",
    )

    val Clock = icon(
        "NoorClock",
        circle(12f, 12f, 9f) + " M12 7.4 V12.3 L15.6 14.4",
    )

    val Calendar = icon(
        "NoorCalendar",
        "M4.6 6.8 H19.4 V20 H4.6 Z M4.6 10.8 H19.4 M8.6 3.8 V7.4 M15.4 3.8 V7.4",
    )

    val Moon = icon(
        "NoorMoon",
        "M20 14.4 A8.6 8.6 0 1 1 9.6 4 A6.9 6.9 0 0 0 20 14.4 Z",
    )

    val Sunrise = icon(
        "NoorSunrise",
        "M4 18.6 H20 M12 4 V12.2 M8.3 8.5 L12 4.8 L15.7 8.5 " +
            "M6.4 15 C7.1 12.4 9.3 10.7 12 10.7 C14.7 10.7 16.9 12.4 17.6 15",
    )

    val Sun = icon(
        "NoorSun",
        circle(12f, 12f, 4.4f) + " M12 2.6 V4.2 M12 19.8 V21.4 " +
            "M2.6 12 H4.2 M19.8 12 H21.4 M5.4 5.4 L6.6 6.6 M17.4 17.4 L18.6 18.6 " +
            "M18.6 5.4 L17.4 6.6 M6.6 17.4 L5.4 18.6",
    )

    val Sunset = icon(
        "NoorSunset",
        "M4 18.6 H20 M12 12 V4 M8.3 7.7 L12 11.4 L15.7 7.7 " +
            "M6.4 15 C7.1 12.4 9.3 10.7 12 10.7 C14.7 10.7 16.9 12.4 17.6 15",
    )

    val Star = icon(
        "NoorStar",
        "M12 3.6 L14.4 9.2 L20.4 9.9 L15.9 14 L17.2 20 L12 16.9 L6.8 20 " +
            "L8.1 14 L3.6 9.9 L9.6 9.2 Z",
    )

    val CloudOff = icon(
        "NoorCloudOff",
        "M4 4 L20 20 M7.4 17.4 A4 4 0 0 1 7.2 9.7 A5.6 5.6 0 0 1 17 9.3 " +
            "A3.7 3.7 0 0 1 16.9 17.4",
    )

    /** Kaaba-inspired cube: the orientation mark inside the Qibla dial. */
    val Kaaba = icon(
        "NoorKaaba",
        "M12 3.2 L19.8 7.2 V16.8 L12 20.8 L4.2 16.8 V7.2 Z M12 3.2 V20.8 " +
            "M4.2 7.2 L12 11.2 L19.8 7.2",
    )

    /** Prayer beads: the tasbih mark. */
    val Beads = icon(
        "NoorBeads",
        circle(12f, 4.4f, 1.6f) + " " + circle(6.9f, 7.2f, 1.6f) + " " +
            circle(17.1f, 7.2f, 1.6f) + " " + circle(4.8f, 12.4f, 1.6f) + " " +
            circle(19.2f, 12.4f, 1.6f) + " " + circle(6.9f, 17.6f, 1.6f) + " " +
            circle(17.1f, 17.6f, 1.6f) + " " + circle(12f, 20.4f, 1.6f),
    )
}
