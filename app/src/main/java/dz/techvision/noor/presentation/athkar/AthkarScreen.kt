package dz.techvision.noor.presentation.athkar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dz.techvision.noor.R
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorEmptyState
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorProgressBar
import dz.techvision.noor.ui.design.NoorScreen
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText

/**
 * Athkar index: one glass card per category with the user's progress through
 * it. Content is bundled, so the screen works with no connectivity.
 */
@Composable
fun AthkarScreen(
    modifier: Modifier = Modifier,
    viewModel: AthkarViewModel,
    onOpenCategory: (String) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = NoorDesign.colors

    NoorScreen(modifier = modifier.testTag("athkar_screen")) {
        Column(Modifier.fillMaxWidth()) {
            NoorText(
                text = stringResource(R.string.athkar_title),
                style = NoorDesign.type.largeTitle,
                color = colors.textPrimary,
            )
            NoorText(
                text = stringResource(R.string.home_practice_title),
                style = NoorDesign.type.subheadline,
                color = colors.textSecondary,
            )
        }

        when (val current = state) {
            AthkarUiState.Loading -> Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                repeat(3) {
                    GlassPane(modifier = Modifier.fillMaxWidth(), elevated = false) {
                        NoorText(
                            text = stringResource(R.string.athkar_loading),
                            style = NoorDesign.type.body,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(NoorSpacing.lg),
                        )
                    }
                }
            }

            AthkarUiState.Error -> NoorEmptyState(
                icon = NoorIcons.Sparkle,
                title = stringResource(R.string.athkar_title),
                description = stringResource(R.string.athkar_error),
                modifier = Modifier
                    .padding(top = NoorSpacing.xxl)
                    .testTag("athkar_error"),
            )

            is AthkarUiState.NoContentBundled -> NoorEmptyState(
                icon = NoorIcons.Sparkle,
                title = stringResource(R.string.athkar_corpus_pending_title),
                description = stringResource(R.string.athkar_corpus_pending_body),
                modifier = Modifier
                    .padding(top = NoorSpacing.xxl)
                    .testTag("athkar_no_content"),
            )

            is AthkarUiState.Ready -> Column(
                modifier = Modifier.testTag("athkar_category_list"),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            ) {
                current.items.forEach { item ->
                    AthkarCategoryCard(
                        item = item,
                        onClick = { onOpenCategory(item.category.id) },
                    )
                }
                NoorText(
                    text = stringResource(R.string.athkar_source_attribution),
                    style = NoorDesign.type.caption,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(top = NoorSpacing.xs),
                )
            }
        }
    }
}

@Composable
private fun AthkarCategoryCard(
    item: AthkarCategoryItem,
    onClick: () -> Unit,
) {
    val colors = NoorDesign.colors
    val title = item.category.titleResKey
    val summary = if (item.progress.hasPrescribedCounts) {
        stringResource(
            R.string.athkar_progress_fmt,
            item.progress.completedDhikr,
            item.progress.prescribedDhikr,
        )
    } else {
        stringResource(R.string.athkar_category_no_prescribed_count)
    }
    val accessibility = stringResource(R.string.athkar_category_open_desc, title, summary)

    GlassPane(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("athkar_category_${item.category.id}")
            .semantics { contentDescription = accessibility },
        onClick = onClick,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(NoorSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(colors.accentSoft, colors.accentSoft.copy(alpha = 0.5f)),
                        ),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                NoorIcon(
                    NoorIcons.Sparkle,
                    null,
                    tint = colors.onAccentSoft,
                    size = 20.dp,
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
                NoorText(
                    text = summary,
                    style = NoorDesign.type.subheadline,
                    color = colors.textTertiary,
                )
                if (item.progress.hasPrescribedCounts) {
                    Spacer(Modifier.size(8.dp))
                    NoorProgressBar(
                        progress = item.progress.fraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("athkar_category_progress_${item.category.id}"),
                    )
                }
            }
            NoorIcon(
                NoorIcons.ChevronRight,
                null,
                tint = colors.textTertiary.copy(alpha = 0.7f),
                size = 15.dp,
            )
        }
    }
}
