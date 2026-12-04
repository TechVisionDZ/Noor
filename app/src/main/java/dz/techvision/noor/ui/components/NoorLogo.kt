package dz.techvision.noor.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dz.techvision.noor.R
import dz.techvision.noor.ui.theme.NoorDimens
import dz.techvision.noor.ui.theme.noorCaption
import dz.techvision.noor.ui.theme.noorLargeTitle
import dz.techvision.noor.ui.fluent.*

/**
 * The NOOR mark: the supplied crescent-and-star artwork, generated into
 * density-aware assets by `tools/branding/GenerateIcons.java`.
 *
 * One asset serves both themes because the mark carries its own deep teal and
 * gold colours and reads on both the light and dark page. It is never redrawn
 * or recoloured here; the artwork stays exactly as supplied.
 */
@Composable
fun NoorLogo(
    modifier: Modifier = Modifier,
    size: Dp = NoorDimens.Logo,
    @Suppress("UNUSED_PARAMETER") onDarkSurface: Boolean = false,
) {
    Image(
        painter = painterResource(R.drawable.noor_logo),
        contentDescription = null,
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        contentScale = ContentScale.Fit,
    )
}

/**
 * The Noor wordmark set in the display serif, so the name keeps the same voice
 * as the rest of the display type instead of arriving as an image.
 */
@Composable
fun NoorWordmark(
    modifier: Modifier = Modifier,
    onDarkSurface: Boolean = false,
) {
    FluentText(
        text = stringResource(R.string.app_name),
        style = FluentTheme.typography.noorLargeTitle,
        color = if (onDarkSurface) Color.White else FluentTheme.colors.primary,
        modifier = modifier,
    )
}

/**
 * Mark and wordmark side by side — the compact brand lockup used in headers.
 *
 * Laid out with a plain [Row], so it mirrors automatically in RTL locales
 * without a separate asset.
 */
@Composable
fun NoorLockup(
    modifier: Modifier = Modifier,
    markSize: Dp = NoorDimens.Logo,
    onDarkSurface: Boolean = false,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
    ) {
        NoorLogo(size = markSize, onDarkSurface = onDarkSurface)
        NoorWordmark(onDarkSurface = onDarkSurface)
    }
}

/**
 * The full stacked lockup: mark above the wordmark and tagline. Reserved for
 * places with room for the whole identity, such as onboarding.
 */
@Composable
fun NoorFullLogo(
    modifier: Modifier = Modifier,
    markSize: Dp = 96.dp,
    tagline: String? = stringResource(R.string.home_header_tagline),
    onDarkSurface: Boolean = false,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NoorDimens.Md),
    ) {
        NoorLogo(size = markSize, onDarkSurface = onDarkSurface)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            NoorWordmark(onDarkSurface = onDarkSurface)
            if (tagline != null) {
                FluentText(
                    text = tagline,
                    style = FluentTheme.typography.noorCaption,
                    color = if (onDarkSurface) {
                        Color.White.copy(alpha = 0.74f)
                    } else {
                        FluentTheme.colors.onSurfaceVariant
                    },
                )
            }
        }
    }
}

