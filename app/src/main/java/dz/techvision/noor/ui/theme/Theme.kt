package dz.techvision.noor.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import dz.techvision.noor.domain.model.ThemeMode
import dz.techvision.noor.ui.fluent.FluentDarkColors
import dz.techvision.noor.ui.fluent.FluentLightColors
import dz.techvision.noor.ui.fluent.FluentTheme
import dz.techvision.noor.ui.fluent.LocalFluentColors
import dz.techvision.noor.ui.fluent.LocalFluentContentColor
import dz.techvision.noor.ui.fluent.LocalFluentIsDark
import dz.techvision.noor.ui.fluent.LocalFluentTypography
import dz.techvision.noor.ui.fluent.NoorFluentTypography

/**
 * Whether the *resolved* Noor theme is dark.
 */
val LocalNoorIsDark = staticCompositionLocalOf { false }

/**
 * Applies the NOOR Fluent theme.
 *
 * Material 3 is not used here: colours, the type ramp and shapes are provided
 * through Fluent composition locals, so every screen reads one design system.
 * The user's stored theme mode is preserved and still drives light/dark.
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
    val colors = if (darkTheme) FluentDarkColors else FluentLightColors

    NoorSystemBars(darkTheme)

    CompositionLocalProvider(
        LocalNoorIsDark provides darkTheme,
        LocalFluentIsDark provides darkTheme,
        LocalFluentColors provides colors,
        LocalFluentTypography provides NoorFluentTypography,
        LocalFluentContentColor provides colors.onBackground,
        content = content,
    )
}

@Composable
private fun NoorSystemBars(darkTheme: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
}
