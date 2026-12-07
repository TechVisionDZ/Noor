package dz.techvision.noor.ui.design

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dz.techvision.noor.R

/**
 * The official NOOR mark.
 *
 * The supplied crescent-and-star artwork is used exactly as delivered: never
 * redrawn, recoloured, regenerated or cropped. It simply sits inside a glass
 * halo so it settles into the new surfaces without changing the identity.
 */
@Composable
fun NoorLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    withHalo: Boolean = true,
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (withHalo) {
            Box(
                Modifier
                    .size(size * 1.16f)
                    .clip(CircleShape)
                    .background(
                        NoorDesign.colors.primarySoft.copy(alpha = 0.55f),
                    ),
            )
        }
        Image(
            painter = painterResource(R.drawable.noor_logo),
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
            contentScale = ContentScale.Fit,
        )
    }
}

/** The wordmark, set in the display serif so the name shares the display voice. */
@Composable
fun NoorWordmark(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    NoorText(
        text = stringResource(R.string.app_name),
        style = NoorDesign.type.title2,
        color = if (color == Color.Unspecified) NoorDesign.colors.textPrimary else color,
        modifier = modifier,
    )
}

/** Mark + wordmark, the compact lockup used in headers. */
@Composable
fun NoorLockup(
    modifier: Modifier = Modifier,
    markSize: Dp = 42.dp,
    tagline: String? = null,
    color: Color = Color.Unspecified,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        NoorLogo(size = markSize)
        Column {
            NoorWordmark(color = color)
            if (tagline != null) {
                NoorText(
                    text = tagline,
                    style = NoorDesign.type.caption,
                    color = if (color == Color.Unspecified) {
                        NoorDesign.colors.textTertiary
                    } else {
                        color.copy(alpha = 0.75f)
                    },
                )
            }
        }
    }
}

/** The full stacked lockup: mark above the wordmark and a tagline. */
@Composable
fun NoorFullLogo(
    modifier: Modifier = Modifier,
    markSize: Dp = 104.dp,
    tagline: String? = null,
    color: Color = Color.Unspecified,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        NoorLogo(size = markSize, withHalo = false)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            NoorText(
                text = stringResource(R.string.app_name),
                style = NoorDesign.type.largeTitle,
                color = if (color == Color.Unspecified) NoorDesign.colors.textPrimary else color,
            )
            if (tagline != null) {
                NoorText(
                    text = tagline,
                    style = NoorDesign.type.subheadline,
                    color = if (color == Color.Unspecified) {
                        NoorDesign.colors.textSecondary
                    } else {
                        color.copy(alpha = 0.8f)
                    },
                )
            }
        }
    }
}
