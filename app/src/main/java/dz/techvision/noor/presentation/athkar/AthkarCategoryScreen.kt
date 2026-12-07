package dz.techvision.noor.presentation.athkar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.athkar.DhikrProgress
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorAuroraBackground
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorEmptyState
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIconButton
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorProgressBar
import dz.techvision.noor.ui.design.NoorProgressRing
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.NoorTopBar
import dz.techvision.noor.ui.design.noorPressable

/**
 * The adhkar of one category.
 *
 * Each dhikr is a glass card with the Arabic text in the reading voice, the
 * translation, and a single explicit repetition control. The whole card is the
 * tap target, and a reset is always one small action away.
 */
@Composable
fun AthkarCategoryScreen(
    modifier: Modifier = Modifier,
    viewModel: AthkarCategoryViewModel,
    onBack: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ready = state as? AthkarCategoryUiState.Ready
    val colors = NoorDesign.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("athkar_category_screen"),
    ) {
        NoorAuroraBackground()
        Column(Modifier.fillMaxSize()) {
            NoorTopBar(
                title = ready?.category?.titleResKey ?: stringResource(R.string.athkar_title),
                onBack = onBack,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .testTag("athkar_top_bar"),
                actions = {
                    if (ready != null && ready.totalCount > 0) {
                        NoorIconButton(
                            icon = NoorIcons.Refresh,
                            contentDescription = stringResource(R.string.athkar_reset_category),
                            onClick = viewModel::resetCategory,
                            tint = colors.textSecondary,
                            size = 40.dp,
                            modifier = Modifier.testTag("athkar_reset_category"),
                        )
                    }
                },
            )

            if (ready != null && ready.totalCount > 0) {
                val summary = if (ready.hasPrescribedCounts) {
                    stringResource(
                        R.string.athkar_category_progress_prescribed_fmt,
                        ready.completedCount,
                        ready.prescribedCount,
                    )
                } else {
                    stringResource(R.string.athkar_category_no_prescribed_count)
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NoorSpacing.lg)
                        .padding(bottom = NoorSpacing.sm),
                ) {
                    NoorText(
                        text = summary,
                        style = NoorDesign.type.caption,
                        color = colors.textTertiary,
                    )
                    if (ready.hasPrescribedCounts) {
                        Spacer(Modifier.size(8.dp))
                        NoorProgressBar(
                            progress = if (ready.prescribedCount == 0) {
                                0f
                            } else {
                                ready.completedCount.toFloat() / ready.prescribedCount
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("athkar_category_progress"),
                        )
                    }
                }
            }

            when (val current = state) {
                AthkarCategoryUiState.Loading -> Unit

                AthkarCategoryUiState.NotFound -> NoorEmptyState(
                    icon = NoorIcons.CheckCircle,
                    title = stringResource(R.string.athkar_title),
                    description = stringResource(R.string.athkar_category_unavailable),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(NoorSpacing.lg)
                        .testTag("athkar_category_unavailable"),
                )

                AthkarCategoryUiState.Error -> NoorEmptyState(
                    icon = NoorIcons.CheckCircle,
                    title = stringResource(R.string.athkar_title),
                    description = stringResource(R.string.athkar_error),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(NoorSpacing.lg)
                        .testTag("athkar_error"),
                )

                is AthkarCategoryUiState.Ready -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("athkar_dhikr_list"),
                    contentPadding = PaddingValues(
                        start = NoorSpacing.lg,
                        end = NoorSpacing.lg,
                        top = NoorSpacing.xs,
                        bottom = NoorSpacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                ) {
                    items(current.items, key = { it.dhikr.id }) { item ->
                        DhikrCard(
                            item = item,
                            onRepeat = { viewModel.repeat(item.dhikr) },
                            onReset = { viewModel.resetDhikr(item.dhikr) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DhikrCard(
    item: AthkarItemUi,
    onRepeat: () -> Unit,
    onReset: () -> Unit,
) {
    val colors = NoorDesign.colors
    val dhikr = item.dhikr
    val target = DhikrProgress.targetOf(dhikr.repeatCount)

    val counterLabel = if (target == null) {
        stringResource(R.string.athkar_count_only_fmt, item.completedRepetitions)
    } else if (item.isComplete) {
        stringResource(R.string.athkar_completed_fmt, target, target)
    } else {
        stringResource(R.string.athkar_remaining_fmt, item.completedRepetitions, target)
    }

    val tapLabel = if (target == null) {
        stringResource(R.string.athkar_repeat_desc_no_target, item.completedRepetitions)
    } else {
        stringResource(R.string.athkar_repeat_desc, target, item.remaining ?: 0)
    }
    val resetLabel = stringResource(R.string.athkar_reset_dhikr)

    GlassPane(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("athkar_dhikr_${dhikr.id}")
            .semantics {
                contentDescription = tapLabel
                liveRegion = LiveRegionMode.Polite
            },
        onClick = onRepeat,
    ) {
        Column(Modifier.padding(NoorSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NoorText(
                    text = if (target == null) {
                        stringResource(R.string.athkar_no_prescribed_count)
                    } else {
                        stringResource(R.string.athkar_repeat_of_fmt, target)
                    },
                    style = NoorDesign.type.caption,
                    color = colors.accent,
                )
                Spacer(Modifier.weight(1f))
                if (item.isComplete) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .background(colors.primarySoft, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        NoorIcon(
                            NoorIcons.Check,
                            null,
                            tint = colors.onPrimarySoft,
                            size = 15.dp,
                        )
                    }
                } else {
                    NoorIconButton(
                        icon = NoorIcons.Refresh,
                        contentDescription = resetLabel,
                        onClick = onReset,
                        tint = colors.textTertiary,
                        size = 34.dp,
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        modifier = Modifier.testTag("athkar_reset_${dhikr.id}"),
                    )
                }
            }

            Spacer(Modifier.size(NoorSpacing.xs))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NoorText(
                    text = dhikr.arabicText,
                    style = NoorDesign.type.arabicDisplay.copy(textDirection = TextDirection.Rtl),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Start,
                )
            }

            if (dhikr.translation != null) {
                Spacer(Modifier.size(NoorSpacing.xs))
                NoorText(
                    text = dhikr.translation,
                    style = NoorDesign.type.subheadline,
                    color = colors.textSecondary,
                )
            }

            if (dhikr.reference != null) {
                Spacer(Modifier.size(6.dp))
                NoorText(
                    text = dhikr.reference,
                    style = NoorDesign.type.caption,
                    color = colors.textTertiary,
                )
            }

            Spacer(Modifier.size(NoorSpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
            ) {
                item.fraction?.let { fraction ->
                    Box(Modifier.size(38.dp)) {
                        NoorProgressRing(
                            progress = fraction,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("athkar_dhikr_progress_${dhikr.id}"),
                            strokeWidth = 3.dp,
                        )
                    }
                }
                NoorText(
                    text = counterLabel,
                    style = NoorDesign.type.footnote,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.weight(1f))
                if (!item.isComplete) {
                    Row(
                        modifier = Modifier
                            .background(colors.primarySoft, CircleShape)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .noorPressable(
                                role = androidx.compose.ui.semantics.Role.Button,
                                onClick = onRepeat,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        NoorIcon(
                            NoorIcons.Plus,
                            null,
                            tint = colors.onPrimarySoft,
                            size = 13.dp,
                        )
                        NoorText(
                            text = stringResource(R.string.athkar_repeat_action),
                            style = NoorDesign.type.caption,
                            color = colors.onPrimarySoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
