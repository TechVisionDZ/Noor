package dz.techvision.noor.presentation.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.quran.RevelationType
import dz.techvision.noor.domain.model.quran.Surah
import dz.techvision.noor.services.ServiceLocator
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorEmptyState
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIconButton
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorScreen
import dz.techvision.noor.ui.design.NoorSecondaryButton
import dz.techvision.noor.ui.design.NoorSpinner
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.noorPressable

/**
 * The Quran library.
 *
 * A quiet editorial header, one search affordance and then the surahs as
 * glass rows: a numeral medallion, the Arabic name in the reading voice, the
 * transliteration, and the revelation metadata underneath.
 */
@Composable
fun QuranScreen(
    onSurahClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onSearchClick: () -> Unit = {},
    onBookmarksClick: () -> Unit = {},
) {
    val viewModel: QuranViewModel = viewModel {
        QuranViewModel(ServiceLocator.quranRepository)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    QuranScreenContent(
        state = state,
        onSurahClick = onSurahClick,
        onRetry = viewModel::retry,
        onSearchClick = onSearchClick,
        onBookmarksClick = onBookmarksClick,
        modifier = modifier,
    )
}

@Composable
private fun QuranScreenContent(
    state: QuranUiState,
    onSurahClick: (Int) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onSearchClick: () -> Unit = {},
    onBookmarksClick: () -> Unit = {},
) {
    NoorScreen(
        modifier = modifier.testTag("quran_screen"),
        scrollable = false,
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
    ) {
        QuranHeader(
            onSearchClick = onSearchClick,
            onBookmarksClick = onBookmarksClick,
        )

        when (state) {
            QuranUiState.Loading -> Box(
                Modifier
                    .fillMaxSize()
                    .testTag("quran_loading"),
                contentAlignment = Alignment.Center,
            ) {
                NoorSpinner(size = 28.dp)
            }

            QuranUiState.Empty -> QuranEmptyState()
            is QuranUiState.Error -> QuranErrorState(onRetry = onRetry)
            is QuranUiState.Success -> SurahList(
                surahs = state.surahs,
                onSurahClick = onSurahClick,
            )
        }
    }
}

@Composable
private fun QuranHeader(
    onSearchClick: () -> Unit,
    onBookmarksClick: () -> Unit,
) {
    val colors = NoorDesign.colors
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
        ) {
            Column(Modifier.weight(1f)) {
                NoorText(
                    text = stringResource(R.string.quran_title),
                    style = NoorDesign.type.largeTitle,
                    color = colors.textPrimary,
                )
                NoorText(
                    text = stringResource(R.string.quran_subtitle),
                    style = NoorDesign.type.subheadline,
                    color = colors.textSecondary,
                )
            }
            NoorIconButton(
                icon = NoorIcons.Bookmark,
                contentDescription = stringResource(R.string.quran_action_bookmarks),
                onClick = onBookmarksClick,
                modifier = Modifier.testTag("quran_bookmarks_button"),
            )
        }

        Spacer(Modifier.size(NoorSpacing.md))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .background(colors.glassTint, CircleShape)
                .testTag("quran_search_button")
                .noorSearchClickable(onSearchClick)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NoorIcon(
                NoorIcons.Search,
                null,
                tint = colors.textTertiary,
                size = 17.dp,
            )
            NoorText(
                text = stringResource(R.string.quran_search_hint),
                style = NoorDesign.type.body,
                color = colors.textTertiary,
            )
        }
    }
}

@Composable
private fun Modifier.noorSearchClickable(onClick: () -> Unit): Modifier =
    this.noorPressable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)

@Composable
private fun ColumnScope.QuranEmptyState() {
    NoorEmptyState(
        icon = NoorIcons.Book,
        title = stringResource(R.string.quran_empty_title),
        description = stringResource(R.string.quran_empty_body),
        modifier = Modifier
            .weight(1f)
            .testTag("quran_empty"),
    )
}

@Composable
private fun QuranErrorState(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        NoorEmptyState(
            icon = NoorIcons.Book,
            title = stringResource(R.string.quran_error_title),
            description = stringResource(R.string.quran_error_body),
            modifier = Modifier
                .weight(1f)
                .testTag("quran_error"),
        )
        NoorSecondaryButton(
            text = stringResource(R.string.action_retry),
            onClick = onRetry,
        )
    }
}

@Composable
private fun SurahList(
    surahs: List<Surah>,
    onSurahClick: (Int) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("surah_list"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
        contentPadding = PaddingValues(bottom = NoorSpacing.xl),
    ) {
        items(items = surahs, key = { it.surahNumber }) { surah ->
            SurahRow(surah = surah, onClick = { onSurahClick(surah.surahNumber) })
        }
    }
}

@Composable
private fun SurahRow(surah: Surah, onClick: () -> Unit) {
    val colors = NoorDesign.colors
    val accessibilityLabel = stringResource(
        R.string.quran_surah_accessibility_fmt,
        surah.surahNumber,
        surah.nameArabic,
    )

    GlassPane(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("surah_row_${surah.surahNumber}")
            .semantics(mergeDescendants = true) { contentDescription = accessibilityLabel },
        shape = RoundedCornerShape(22.dp),
        elevated = false,
        onClick = onClick,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SurahMedallion(surah.surahNumber)
            Column(Modifier.weight(1f)) {
                NoorText(
                    text = surah.nameArabic,
                    style = NoorDesign.type.arabicDisplay.copy(
                        fontSize = NoorDesign.type.arabicDisplay.fontSize * 0.78f,
                        lineHeight = NoorDesign.type.arabicDisplay.lineHeight * 0.62f,
                        textDirection = TextDirection.Rtl,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                NoorText(
                    text = surah.nameTransliteration,
                    style = NoorDesign.type.footnote,
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NoorText(
                        text = stringResource(R.string.quran_ayah_count_fmt, surah.ayahCount),
                        style = NoorDesign.type.caption,
                        color = colors.textTertiary,
                    )
                    NoorText(
                        text = "·",
                        style = NoorDesign.type.caption,
                        color = colors.textTertiary,
                    )
                    NoorText(
                        text = stringResource(surah.revelationType.labelRes()),
                        style = NoorDesign.type.caption,
                        color = colors.textTertiary,
                    )
                }
            }
            NoorIcon(
                NoorIcons.ChevronRight,
                null,
                tint = colors.textTertiary.copy(alpha = 0.6f),
                size = 15.dp,
            )
        }
    }
}

/** A soft lozenge with the surah numeral, drawn rather than boxed. */
@Composable
private fun SurahMedallion(number: Int) {
    val colors = NoorDesign.colors
    Box(
        modifier = Modifier
            .size(46.dp)
            .drawBehind {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(
                            colors.primarySoft,
                            colors.primarySoft.copy(alpha = 0.55f),
                        ),
                    ),
                    radius = size.minDimension / 2f,
                    center = center,
                )
                drawCircle(
                    color = colors.primary.copy(alpha = 0.28f),
                    radius = size.minDimension / 2f - 1.dp.toPx(),
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        NoorText(
            text = number.toString(),
            style = NoorDesign.type.footnote,
            color = colors.onPrimarySoft,
            textAlign = TextAlign.Center,
        )
    }
}

private fun RevelationType.labelRes(): Int = when (this) {
    RevelationType.MECCAN -> R.string.quran_revelation_meccan
    RevelationType.MEDINAN -> R.string.quran_revelation_medinan
}
