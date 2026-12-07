package dz.techvision.noor.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import dz.techvision.noor.domain.model.ThemeMode
import dz.techvision.noor.ui.design.IvoryPalette
import dz.techvision.noor.ui.design.LocalNoorColors
import dz.techvision.noor.ui.design.LocalNoorContentColor
import dz.techvision.noor.ui.design.LocalNoorTypography
import dz.techvision.noor.ui.design.NightPalette
import dz.techvision.noor.ui.design.NoorType

/**
 * Applies the NOOR 1.5 design system.
 *
 * The theme resolves the stored light/dark preference and provides the palette,
 * the type ramp and a default foreground through composition locals. No
 * Material theme is involved: every control in the app is drawn from the Noor
 * design package, so the identity is exactly what is defined there.
 */
@Composable
fun NoorTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = if (dark) NightPalette else IvoryPalette

    NoorSystemBars(dark)

    CompositionLocalProvider(
        LocalNoorColors provides palette,
        LocalNoorTypography provides NoorType,
        LocalNoorContentColor provides palette.textPrimary,
        content = content,
    )
}

@Composable
private fun NoorSystemBars(dark: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
}
