package dz.techvision.noor.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dz.techvision.noor.navigation.NoorTab
import dz.techvision.noor.navigation.toTabItem
import dz.techvision.noor.ui.design.NoorTabBar

/**
 * The NOOR navigation surface.
 *
 * Tabs, order, routes and the onTabSelected contract are unchanged; the visual
 * treatment is the new floating glass capsule from the design system.
 */
@Composable
fun NoorBottomBar(
    currentRoute: String?,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = NoorTab.entries.map { it.toTabItem(stringResource(it.labelRes)) }
    Box(modifier = modifier.fillMaxWidth()) {
        NoorTabBar(
            items = items,
            currentRoute = currentRoute,
            onSelect = onTabSelected,
        )
    }
}
