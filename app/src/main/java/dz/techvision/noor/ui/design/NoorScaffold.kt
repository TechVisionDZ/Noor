package dz.techvision.noor.ui.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The shared page shell: aurora canvas plus a single, generously padded
 * content column. Screens never paint their own background, so every
 * destination shares the same light, depth and rhythm.
 */
@Composable
fun NoorScreen(
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    horizontalPadding: Dp = NoorSpacing.screenPadding,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(NoorSpacing.lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        NoorAuroraBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier,
                )
                .padding(horizontal = horizontalPadding)
                .padding(top = NoorSpacing.xs, bottom = NoorSpacing.xxl),
            verticalArrangement = verticalArrangement,
        ) {
            content()
        }
    }
}

/**
 * Translucent navigation bar used by the detail screens (Quran reader,
 * settings sub-pages, search). The title is centred like a modern mobile
 * navigation bar and the two slots stay at least 44dp.
 */
@Composable
fun NoorTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = NoorDesign.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onBack != null) {
            NoorIconButton(
                icon = NoorIcons.Back,
                contentDescription = null,
                onClick = onBack,
                size = 40.dp,
            )
        }
        Column(Modifier.weight(1f)) {
            NoorText(
                text = title,
                style = NoorDesign.type.headline,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                NoorText(
                    text = subtitle,
                    style = NoorDesign.type.caption,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
        actions()
    }
}

/** One destination in the floating tab bar. */
data class NoorTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Floating glass tab bar.
 *
 * Instead of a full-width slab, the navigation is a capsule that hovers above
 * the content with the system inset respected below it. The active tab is
 * marked by an emerald lozenge that grows behind the glyph, and the label
 * carries the state change for anyone who cannot see the colour.
 */
@Composable
fun NoorTabBar(
    items: List<NoorTabItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorDesign.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassPane(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            tint = if (colors.isDark) colors.surfaceSecondary.copy(alpha = 0.92f) else colors.glassTintStrong,
            elevated = true,
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                items.forEach { item ->
                    NoorTabBarItem(
                        item = item,
                        selected = item.route == currentRoute,
                        onClick = { onSelect(item.route) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.NoorTabBarItem(
    item: NoorTabItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorDesign.colors
    val tint by animateColorAsState(
        targetValue = if (selected) colors.onPrimarySoft else colors.textTertiary,
        animationSpec = tween(NoorMotion.standard),
        label = "noor_tab_tint",
    )
    val pill by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(NoorMotion.standard, easing = NoorMotion.emphasis),
        label = "noor_tab_pill",
    )
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(CircleShape)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(width = 44.dp, height = 28.dp)
                    .graphicsLayer {
                        scaleX = if (pill > 0f) 0.6f + 0.4f * pill else 0.001f
                        scaleY = if (pill > 0f) 0.6f + 0.4f * pill else 0.001f
                        alpha = pill
                    }
                    .background(colors.primarySoft, CircleShape),
            )
            NoorIcon(
                icon = item.icon,
                contentDescription = null,
                tint = tint,
                size = 21.dp,
            )
        }
        Box(Modifier.height(3.dp))
        NoorText(
            text = item.label,
            style = NoorDesign.type.caption,
            color = tint,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

/** Card wrapper that keeps the standard inner padding in one place. */
@Composable
fun NoorCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(NoorSpacing.cardPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassPane(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
            content = content,
        )
    }
}

/** Compact icon + label stat used under dials and heroes. */
@Composable
fun NoorStatPill(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    val colors = NoorDesign.colors
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(
                if (highlight) colors.primarySoft else colors.glassTint,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        NoorIcon(
            icon = icon,
            contentDescription = null,
            tint = if (highlight) colors.onPrimarySoft else colors.textSecondary,
            size = 15.dp,
        )
        NoorText(
            text = value,
            style = NoorDesign.type.footnote,
            color = if (highlight) colors.onPrimarySoft else colors.textSecondary,
            maxLines = 1,
        )
        NoorText(
            text = label,
            style = NoorDesign.type.caption,
            color = if (highlight) {
                colors.onPrimarySoft.copy(alpha = 0.7f)
            } else {
                colors.textTertiary
            },
            maxLines = 1,
        )
    }
}

/** Thin gold line used to separate major blocks inside a pane. */
@Composable
fun NoorInsetDivider(modifier: Modifier = Modifier, startIndent: Dp = 0.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = startIndent)
            .height(0.8.dp)
            .background(NoorDesign.colors.separator),
    )
}

/** Width helper so long copy never runs edge to edge on tablets. */
@Composable
fun Modifier.noorReadingWidth(): Modifier = this.width(NoorSpacing.readingMax)
