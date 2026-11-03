package dz.techvision.noor.ui.theme

import androidx.compose.ui.graphics.Color

// Brand palette — "Deep Emerald & Warm Gold" ----------------------------------
//
// Official Noor brand direction:
// - Deep emerald green as the primary brand color.
// - Dark forest green for premium surfaces and important visual elements.
// - Elegant warm gold accents.
// - Clean white and warm ivory backgrounds.

// Emerald scale — deep forest green through to emerald primary and soft tints.
val NoorEmerald900 = Color(0xFF041008) // deep forest black/green
val NoorEmerald800 = Color(0xFF062813) // dark forest surface
val NoorEmerald700 = Color(0xFF0B4021) // deep emerald — primary brand colour
val NoorEmerald600 = Color(0xFF10522B) // emerald accent / buttons
val NoorEmerald500 = Color(0xFF186838) // hero gradient top
val NoorEmerald400 = Color(0xFF24854B)
val NoorEmerald300 = Color(0xFF4CA771) // soft emerald accent
val NoorEmerald200 = Color(0xFF8CD2AA)
val NoorEmerald100 = Color(0xFFD3EFE0)
val NoorEmerald50 = Color(0xFFFBF9F4)  // warm ivory / clean white page background

// Forest scale — dark mode surfaces. Deliberately rich and peaceful.
val NoorForest950 = Color(0xFF020804)
val NoorForest900 = Color(0xFF041008) // dark mode page background
val NoorForest850 = Color(0xFF07170D)
val NoorForest800 = Color(0xFF0B2213) // default dark card surface
val NoorForest700 = Color(0xFF102E1B)
val NoorForest600 = Color(0xFF173F26) // soft green container in dark mode
val NoorForest500 = Color(0xFF205233)

// Text tones
val NoorInk = Color(0xFF062010) // light-mode primary text
val NoorInkMuted = Color(0xFF405A48) // light-mode secondary text
val NoorOnDark = Color(0xFFF1F7F3) // dark-mode primary text
val NoorOnDarkMuted = Color(0xFFAFC4B5) // dark-mode secondary text

// Accent — elegant warm gold. ------------------------------------------------
val NoorGold = Color(0xFFD4AF37) // primary warm gold
val NoorGoldText = Color(0xFF8B6B15) // text-safe gold on light surfaces
val NoorGoldLight = Color(0xFFEED77A) // bright gold on dark surfaces
val NoorGoldContainerLight = Color(0xFFFBF4D8)
val NoorOnGoldContainer = Color(0xFF4A3805)
val NoorGoldContainerDark = Color(0xFF4A3D12)
val NoorOnGoldContainerDark = Color(0xFFFDF6DE)

// Hairlines and dividers
val NoorHairlineLight = Color(0xFFD6E6DC)
val NoorHairlineDark = Color(0xFF1E422B)
val NoorOutlineLight = Color(0xFF5A7862)
val NoorOutlineDark = Color(0xFF85AB92)

// Translucent glass layers
val NoorGlassLight = Color(0xF2FBF9F4)
val NoorGlassDark = Color(0xF20B2213)
val NoorGlassBorderLight = Color(0x40D4AF37)
val NoorGlassBorderDark = Color(0x33D4AF37)

// Hero gradient — signature emerald & gold surface
val NoorHeroTop = Color(0xFF10522B)
val NoorHeroBottom = Color(0xFF062813)
val NoorHeroMotif = Color(0x1AD4AF37)

// Light scheme derived tones ---------------------------------------------------
val LightPrimaryContainer = Color(0xFFD3EFE0)
val OnLightPrimaryContainer = Color(0xFF042412)
val LightOnSecondaryContainer = Color(0xFF042412)
val LightSurfaceVariant = Color(0xFFEAF4EE)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFFBF9F4)
val LightSurfaceContainer = Color(0xFFF2F8F4)
val LightSurfaceContainerHigh = Color(0xFFE6F2EA)
val LightSurfaceContainerHighest = Color(0xFFD9ECE1)
val LightSurfaceBright = Color(0xFFFFFFFF)
val LightScrimEmerald = Color(0x140B4021)

// Dark scheme derived tones ----------------------------------------------------
val DarkPrimary = Color(0xFF62C78E)
val OnDarkPrimary = Color(0xFF04180C)
val DarkOnSecondaryContainer = Color(0xFFD3EFE0)
val DarkSurfaceVariant = Color(0xFF133621)
val DarkSurfaceContainerLowest = Color(0xFF020804)
val DarkSurfaceContainerLow = Color(0xFF07170D)
val DarkSurfaceContainer = Color(0xFF0B2213)
val DarkSurfaceContainerHigh = Color(0xFF122E1B)
val DarkSurfaceContainerHighest = Color(0xFF193B24)
val DarkSurfaceBright = Color(0xFF225234)
val DarkScrimEmerald = Color(0x1F62C78E)

/**
 * The warm gold accent, resolved for the active theme.
 */
object NoorAccent {
    val Decorative: Color = NoorGold
    val Text: Color = NoorGoldText
}
