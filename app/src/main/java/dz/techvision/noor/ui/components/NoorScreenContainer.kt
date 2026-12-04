package dz.techvision.noor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import dz.techvision.noor.ui.fluent.FluentTheme
import dz.techvision.noor.ui.theme.NoorDimens

/**
 * Standard full-screen container.
 *
 * A flat Fluent canvas: layering is expressed by the cards and surfaces placed
 * on top, not by a background gradient, so text contrast is predictable in
 * both themes.
 */
@Composable
fun NoorScreenContainer(
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    horizontalPadding: Dp = NoorDimens.Lg,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(NoorDimens.Lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FluentTheme.colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (scrollable) {
                        Modifier.verticalScroll(rememberScrollState())
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = horizontalPadding, vertical = NoorDimens.Lg),
            verticalArrangement = verticalArrangement,
        ) {
            content()
        }
    }
}
