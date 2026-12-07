package dz.techvision.noor.presentation.quran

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dz.techvision.noor.R
import dz.techvision.noor.services.ServiceLocator
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorAuroraBackground
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorEmptyState
import dz.techvision.noor.ui.design.NoorIconButton
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorSpinner
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.NoorTopBar

/** Locally saved ayah bookmarks, ordered newest first. */
@Composable
fun QuranBookmarksScreen(
    onBack: () -> Unit,
    onOpenAyah: (surahNumber: Int, ayahNumberInSurah: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: QuranBookmarksViewModel = viewModel {
        QuranBookmarksViewModel(
            bookmarks = ServiceLocator.quranBookmarksRepository,
            repository = ServiceLocator.quranRepository,
        )
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("quran_bookmarks_screen"),
    ) {
        NoorAuroraBackground()
        Column(Modifier.fillMaxSize()) {
            NoorTopBar(
                title = stringResource(R.string.quran_bookmarks_title),
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            when (val current = state) {
                QuranBookmarksUiState.Loading -> Box(
                    Modifier
                        .fillMaxSize()
                        .testTag("bookmarks_loading"),
                    contentAlignment = Alignment.Center,
                ) { NoorSpinner(size = 28.dp) }

                QuranBookmarksUiState.Empty -> Box(
                    Modifier
                        .fillMaxSize()
                        .padding(NoorSpacing.lg)
                        .testTag("bookmarks_empty"),
                    contentAlignment = Alignment.Center,
                ) {
                    NoorEmptyState(
                        icon = NoorIcons.Bookmark,
                        title = stringResource(R.string.quran_bookmarks_empty_title),
                        description = stringResource(R.string.quran_bookmarks_empty_body),
                    )
                }

                QuranBookmarksUiState.Error -> Box(
                    Modifier
                        .fillMaxSize()
                        .padding(NoorSpacing.lg)
                        .testTag("bookmarks_error"),
                    contentAlignment = Alignment.Center,
                ) {
                    NoorEmptyState(
                        icon = NoorIcons.Bookmark,
                        title = stringResource(R.string.quran_bookmarks_error_title),
                        description = stringResource(R.string.quran_bookmarks_error_body),
                    )
                }

                is QuranBookmarksUiState.Ready -> {
                    NoorText(
                        text = stringResource(
                            R.string.quran_bookmarks_count_fmt,
                            current.items.size,
                        ),
                        style = NoorDesign.type.caption,
                        color = NoorDesign.colors.textTertiary,
                        modifier = Modifier.padding(horizontal = NoorSpacing.lg),
                    )
                    Spacer(Modifier.size(NoorSpacing.xs))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("bookmarks_list"),
                        verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                        contentPadding = PaddingValues(
                            start = NoorSpacing.lg,
                            end = NoorSpacing.lg,
                            bottom = NoorSpacing.xxl,
                        ),
                    ) {
                        items(
                            items = current.items,
                            key = { it.bookmark.ref.globalAyahNumber },
                        ) { item ->
                            BookmarkRow(
                                item = item,
                                onOpen = {
                                    onOpenAyah(
                                        item.bookmark.ref.surahNumber,
                                        item.bookmark.ref.ayahNumberInSurah,
                                    )
                                },
                                onRemove = { viewModel.remove(item.bookmark) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkRow(
    item: BookmarkItem,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = NoorDesign.colors
    val surahLabel = item.surah?.nameTransliteration ?: item.bookmark.ref.surahNumber.toString()
    val openLabel = stringResource(
        R.string.quran_bookmarks_open_fmt,
        surahLabel,
        item.bookmark.ref.ayahNumberInSurah,
    )
    val removeLabel = stringResource(
        R.string.quran_bookmarks_remove_fmt,
        surahLabel,
        item.bookmark.ref.ayahNumberInSurah,
    )

    GlassPane(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bookmark_${item.bookmark.ref.globalAyahNumber}")
            .semantics(mergeDescendants = true) { contentDescription = openLabel },
        shape = RoundedCornerShape(20.dp),
        elevated = false,
        onClick = onOpen,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = NoorSpacing.md, top = NoorSpacing.xs, bottom = NoorSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp),
            ) {
                NoorText(
                    text = item.surah?.nameArabic ?: surahLabel,
                    style = NoorDesign.type.title3.copy(textDirection = TextDirection.Rtl),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                NoorText(
                    text = stringResource(
                        R.string.quran_ayah_number_fmt,
                        item.bookmark.ref.ayahNumberInSurah,
                    ),
                    style = NoorDesign.type.caption,
                    color = colors.accent,
                )
            }
            NoorIconButton(
                icon = NoorIcons.BookmarkFilled,
                contentDescription = removeLabel,
                onClick = onRemove,
                tint = colors.primary,
                size = 40.dp,
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                modifier = Modifier
                    .testTag("bookmark_remove_${item.bookmark.ref.globalAyahNumber}")
                    .semantics { contentDescription = removeLabel },
            )
        }
    }
}
