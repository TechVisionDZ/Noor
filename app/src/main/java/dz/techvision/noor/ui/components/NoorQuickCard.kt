package dz.techvision.noor.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dz.techvision.noor.ui.theme.NoorDimens
import dz.techvision.noor.ui.theme.noorLabel
import dz.techvision.noor.ui.fluent.*

/**
 * Quick-access tile for the Home grid: a soft blue icon chip above the label.
 *
 * The chip carries the icon in brand blue and the label stays in body text, so
 * a row of tiles reads as one system rather than five separate buttons.
 */
@Composable
fun NoorQuickCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FluentSurface(
        onClick = onClick,
        modifier = modifier
            .height(NoorDimens.QuickCardHeight)
            .fillMaxWidth(),
        shape = FluentTheme.shapes.medium,
        color = FluentTheme.colors.surfaceContainerLow,
        contentColor = FluentTheme.colors.onSurface,
        border = BorderStroke(
            NoorDimens.Hairline,
            FluentTheme.colors.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = NoorDimens.Sm, vertical = NoorDimens.Md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            FluentSurface(
                color = FluentTheme.colors.primaryContainer,
                shape = FluentTheme.shapes.small,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    FluentIcon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = FluentTheme.colors.onPrimaryContainer,
                        modifier = Modifier.size(NoorDimens.Md + 2.dp),
                    )
                }
            }
            Box(Modifier.height(NoorDimens.Sm))
            FluentText(
                text = title,
                style = FluentTheme.typography.noorLabel,
                color = FluentTheme.colors.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

