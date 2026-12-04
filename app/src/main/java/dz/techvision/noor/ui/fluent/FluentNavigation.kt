package dz.techvision.noor.ui.fluent

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/**
 * Fluent page scaffold.
 *
 * Bars are laid out as real blocks rather than overlaid, so no content is ever
 * hidden underneath chrome. The content lambda still receives a [PaddingValues]
 * for API familiarity, but it is already inset by the layout.
 */
@Composable
fun FluentScaffold(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    contentWindowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    content: @Composable (PaddingValues) -> Unit,
) {
    val colors = FluentTheme.colors
    val background = if (containerColor == Color.Unspecified) colors.background else containerColor
    val foreground = if (contentColor == Color.Unspecified) colors.contentColorFor(background) else contentColor
    val hasBottomBar = bottomBar != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (contentWindowInsets != WindowInsets(0, 0, 0, 0)) Modifier.windowInsetsPadding(contentWindowInsets) else Modifier),
    ) {
        CompositionLocalProvider(LocalFluentContentColor provides foreground) {
            FluentSurface(
                modifier = Modifier.fillMaxSize(),
                shape = FluentShapes.extraSmall,
                color = background,
                contentColor = foreground,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (topBar != null) topBar()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .then(if (!hasBottomBar) Modifier.navigationBarsPadding() else Modifier),
                    ) {
                        content(PaddingValues(0.dp))
                    }
                    if (bottomBar != null) bottomBar()
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = FluentSpacing.l, bottom = if (hasBottomBar) 88.dp else FluentSpacing.xxl)
                .zIndex(2f),
        ) {
            floatingActionButton()
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (hasBottomBar) 88.dp else FluentSpacing.xl)
                .zIndex(3f),
        ) {
            snackbarHost()
        }
    }
}

/** Sentinel retained for source compatibility with earlier previews. */
private val EmptyComposable: @Composable () -> Unit = {}

@Immutable
data class FluentTopAppBarColors(
    val containerColor: Color,
    val titleContentColor: Color,
    val navigationIconContentColor: Color,
    val actionIconContentColor: Color,
)

object FluentTopBarDefaults {
    @Composable
    fun topAppBarColors(
        containerColor: Color = FluentTheme.colors.surfaceContainerLowest,
        titleContentColor: Color = FluentTheme.colors.onSurface,
        navigationIconContentColor: Color = FluentTheme.colors.onSurfaceVariant,
        actionIconContentColor: Color = FluentTheme.colors.onSurfaceVariant,
    ): FluentTopAppBarColors = FluentTopAppBarColors(
        containerColor = containerColor,
        titleContentColor = titleContentColor,
        navigationIconContentColor = navigationIconContentColor,
        actionIconContentColor = actionIconContentColor,
    )
}

/**
 * Fluent top app bar: 56dp, hairline bottom edge, tight title typography and
 * slots for navigation and actions.
 */
@Composable
fun FluentTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: FluentTopAppBarColors = FluentTopBarDefaults.topAppBarColors(),
    windowInsets: WindowInsets = WindowInsets.statusBars,
) {
    FluentSurface(
        modifier = modifier.fillMaxWidth(),
        shape = FluentShapes.extraSmall,
        color = colors.containerColor,
        contentColor = colors.titleContentColor,
        border = BorderStroke(FluentElevation.stroke, FluentTheme.colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                .heightIn(min = FluentSpacing.appBarHeight)
                .padding(horizontal = FluentSpacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (navigationIcon !== EmptyComposable) {
                Box(Modifier.size(FluentSpacing.minTouchTarget)) {
                    CompositionLocalProvider(LocalFluentContentColor provides colors.navigationIconContentColor) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            navigationIcon()
                        }
                    }
                }
                Spacer(Modifier.width(FluentSpacing.xs))
            }
            Box(Modifier.weight(1f)) {
                CompositionLocalProvider(LocalFluentContentColor provides colors.titleContentColor) {
                    title()
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FluentSpacing.xxs),
            ) {
                CompositionLocalProvider(LocalFluentContentColor provides colors.actionIconContentColor) {
                    actions()
                }
            }
        }
    }
}

/**
 * Fluent bottom navigation: a solid layer with a hairline top edge, a slim
 * accent indicator above the selected destination and 48dp touch targets.
 */
@Composable
fun FluentNavigationBar(
    modifier: Modifier = Modifier,
    containerColor: Color = FluentTheme.colors.surfaceContainerLowest,
    contentColor: Color = FluentTheme.colors.onSurfaceVariant,
    content: @Composable RowScope.() -> Unit,
) {
    FluentSurface(
        modifier = modifier.fillMaxWidth(),
        shape = FluentShapes.extraSmall,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(FluentElevation.stroke, FluentTheme.colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(min = 64.dp)
                .padding(vertical = FluentSpacing.xs),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * One destination in the Fluent bottom navigation bar.
 */
@Composable
fun RowScope.FluentNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = FluentTheme.colors
    val tint by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
        animationSpec = tween(FluentMotion.normal),
        label = "fluent_nav_item_tint",
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(FluentMotion.normal),
        label = "fluent_nav_item_indicator",
    )

    Column(
        modifier = modifier
            .weight(1f)
            .fluentClickable(
                enabled = enabled,
                shape = FluentShapes.medium,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = FluentSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(28.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .backgroundCompatible(colors.primaryContainer.copy(alpha = 0.9f * indicatorAlpha)),
            )
            FluentIcon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
        if (label != null) {
            Spacer(Modifier.size(2.dp))
            FluentText(
                text = label,
                color = tint,
                style = FluentTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Rounded pill background that respects the active corner scale. */
private fun Modifier.backgroundCompatible(color: Color): Modifier =
    this.background(color, FluentShapes.medium)

/**
 * Fluent navigation drawer: a persistent side panel of destinations.
 */
@Composable
fun FluentNavigationDrawer(
    modifier: Modifier = Modifier,
    header: @Composable (ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    FluentSurface(
        modifier = modifier.fillMaxSize(),
        shape = FluentShapes.extraSmall,
        color = FluentTheme.colors.surfaceContainerLowest,
        contentColor = FluentTheme.colors.onSurface,
        border = BorderStroke(FluentElevation.stroke, FluentTheme.colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(FluentSpacing.m),
            verticalArrangement = Arrangement.spacedBy(FluentSpacing.xxs),
        ) {
            if (header != null) {
                header()
                Spacer(Modifier.size(FluentSpacing.s))
            }
            content()
        }
    }
}

/** One destination inside a Fluent navigation drawer. */
@Composable
fun FluentNavigationDrawerItem(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
    badge: String? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = FluentTheme.colors
    FluentSurface(
        modifier = modifier.fillMaxWidth(),
        shape = FluentShapes.medium,
        color = if (selected) colors.primaryContainer else Color.Transparent,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        onClick = onClick,
        role = Role.Tab,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = FluentSpacing.minTouchTarget)
                .padding(horizontal = FluentSpacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FluentSpacing.m),
        ) {
            if (icon != null) {
                FluentIcon(icon, contentDescription = null, modifier = Modifier.size(FluentSpacing.iconSize))
            }
            FluentText(
                text = label,
                style = FluentTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (badge != null) {
                FluentText(
                    text = badge,
                    style = FluentTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}

/** Disclosure chevron used by list rows; mirrored automatically in RTL. */
@Composable
internal fun FluentChevron(modifier: Modifier = Modifier, tint: Color = Color.Unspecified) {
    FluentIcon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(FluentSpacing.iconSize),
    )
}

/** Standard trailing padding for content that sits under a top bar. */
internal val FluentTopBarGap: Dp = 8.dp
