package dz.techvision.noor.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import dz.techvision.noor.domain.model.ThemeMode

/**
 * Whether the *resolved* Noor theme is dark.
 */
val LocalNoorIsDark = staticCompositionLocalOf { false }

private val LightColors = lightColorScheme(
    primary = NoorEmerald700,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = OnLightPrimaryContainer,
    inversePrimary = NoorEmerald300,
    secondary = NoorEmerald600,
    onSecondary = Color.White,
    secondaryContainer = LightPrimaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = NoorGoldText,
    onTertiary = Color.White,
    tertiaryContainer = NoorGoldContainerLight,
    onTertiaryContainer = NoorOnGoldContainer,
    background = NoorEmerald50,
    onBackground = NoorInk,
    surface = NoorEmerald50,
    onSurface = NoorInk,
    surfaceBright = LightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = NoorInkMuted,
    outline = NoorOutlineLight,
    outlineVariant = NoorHairlineLight,
    scrim = LightScrimEmerald,
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = OnDarkPrimary,
    primaryContainer = NoorForest600,
    onPrimaryContainer = DarkOnSecondaryContainer,
    inversePrimary = NoorEmerald700,
    secondary = NoorEmerald300,
    onSecondary = Color(0xFF04180C),
    secondaryContainer = NoorForest600,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = NoorGoldLight,
    onTertiary = Color(0xFF382B05),
    tertiaryContainer = NoorGoldContainerDark,
    onTertiaryContainer = NoorOnGoldContainerDark,
    background = NoorForest900,
    onBackground = NoorOnDark,
    surface = NoorForest900,
    onSurface = NoorOnDark,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = NoorOnDarkMuted,
    outline = NoorOutlineDark,
    outlineVariant = NoorHairlineDark,
    scrim = DarkScrimEmerald,
)

/**
 * Applies the Noor Material 3 theme with Deep Emerald & Warm Gold brand direction.
 */
@Composable
fun NoorTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    NoorSystemBars(darkTheme)

    CompositionLocalProvider(LocalNoorIsDark provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = NoorTypography,
            shapes = NoorShapes,
            content = content,
        )
    }
}

@Composable
private fun NoorSystemBars(darkTheme: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
}
