package dz.techvision.noor.presentation.quran

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.quran.Ayah
import dz.techvision.noor.domain.model.quran.RevelationType
import dz.techvision.noor.domain.model.quran.Surah
import dz.techvision.noor.services.ServiceLocator
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorEmptyState
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIconButton
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorSecondaryButton
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorSpinner
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.NoorTopBar
import dz.techvision.noor.ui.design.OrnamentalRule
import dz.techvision.noor.ui.design.noorPressable

/** Header + trailing attribution occupy the first and last items of the list. */
private const val LEADING_HEADER_ITEMS = 1

/**
 * The reading experience.
 *
 * This screen deliberately strips the interface back: no cards around every
 * verse, no chrome beyond a translucent bar and the player. The Arabic text
 * sits directly on the paper with generous leading, and the ayah markers are
 * small gold lozenges — the page, not the app, should be what the reader sees.
 */
@Composable
fun QuranReaderScreen(
    surahNumber: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialAyahNumber: Int? = null,
) {
    val viewModel: QuranReaderViewModel = viewModel {
        QuranReaderViewModel(
            repository = ServiceLocator.quranRepository,
            surahNumber = surahNumber,
            initialAyahNumber = initialAyahNumber,
            bookmarks = ServiceLocator.quranBookmarksRepository,
            readingProgress = ServiceLocator.readingProgressRepository,
            audio = ServiceLocator.quranAudioController,
        )
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    val requestNotificationPermissionOnce: () -> Unit = {
        if (!NotificationPermissionAsked.value) {
            NotificationPermissionAsked.value = true
            if (
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    QuranReaderScreenContent(
        surahNumber = surahNumber,
        state = state,
        reciters = ServiceLocator.quranAudioController.reciters,
        onBack = {
            viewModel.flushProgress()
            onBack()
        },
        onRetry = viewModel::retry,
        onAyahClick = viewModel::selectAyah,
        onBookmarkClick = viewModel::toggleBookmarkOf,
        onPlayAyah = { ayah ->
            requestNotificationPermissionOnce()
            viewModel.playAyah(ayah)
        },
        onTogglePlayback = {
            requestNotificationPermissionOnce()
            viewModel.togglePlayback()
        },
        onNextAyah = viewModel::skipToNextAyah,
        onPreviousAyah = viewModel::skipToPreviousAyah,
        onSeek = viewModel::seekAudio,
        onRepeatChange = viewModel::setRepeatCurrentSurah,
        onReciterSelected = viewModel::selectReciter,
        modifier = modifier,
    )
}

@Composable
private fun QuranReaderScreenContent(
    surahNumber: Int,
    state: QuranReaderUiState,
    reciters: List<dz.techvision.noor.domain.model.quran.Reciter>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAyahClick: (Int) -> Unit,
    onBookmarkClick: (Ayah) -> Unit,
    onPlayAyah: (Ayah) -> Unit,
    onTogglePlayback: () -> Unit,
    onNextAyah: () -> Unit,
    onPreviousAyah: () -> Unit,
    onSeek: (Long) -> Unit,
    onRepeatChange: (Boolean) -> Unit,
    onReciterSelected: (dz.techvision.noor.domain.model.quran.Reciter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(listState, (state as? QuranReaderUiState.Ready)?.ayahs?.size) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { visibleIndex ->
            onAyahClick(visibleIndex - LEADING_HEADER_ITEMS)
        }
    }

    LaunchedEffect((state as? QuranReaderUiState.Ready)?.currentIndex) {
        val ready = state as? QuranReaderUiState.Ready ?: return@LaunchedEffect
        val target = ready.currentIndex + LEADING_HEADER_ITEMS
        val isVisible = listState.layoutInfo.visibleItemsInfo.any { it.index == target }
        if (!isVisible) {
            listState.animateScrollToItem(target.coerceAtLeast(0))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("quran_reader_screen"),
    ) {
        dz.techvision.noor.ui.design.NoorAuroraBackground()
        Column(Modifier.fillMaxSize()) {
            NoorTopBar(
                title = (state as? QuranReaderUiState.Ready)?.surah?.nameArabic
                    ?: stringResource(R.string.quran_title),
                subtitle = if (surahNumber > 0) {
                    stringResource(R.string.quran_surah_number_fmt, surahNumber)
                } else {
                    null
                },
                onBack = onBack,
                modifier = Modifier.testTag("reader_top_bar").padding(horizontal = 8.dp),
            )

            when (val current = state) {
                QuranReaderUiState.Loading -> Box(
                    Modifier
                        .fillMaxSize()
                        .testTag("reader_loading"),
                    contentAlignment = Alignment.Center,
                ) { NoorSpinner(size = 28.dp) }

                QuranReaderUiState.Empty -> ReaderEmptyState()
                is QuranReaderUiState.Error -> ReaderErrorState(
                    error = current.kind,
                    onRetry = onRetry,
                )

                is QuranReaderUiState.Ready -> {
                    ReaderContent(
                        state = current,
                        listState = listState,
                        onAyahClick = onAyahClick,
                        onBookmarkClick = onBookmarkClick,
                        onPlayAyah = onPlayAyah,
                    )
                    current.audio?.let { playback ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .align(Alignment.CenterHorizontally)
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 10.dp),
                        ) {
                            QuranAudioBar(
                                state = playback,
                                reciters = reciters,
                                onTogglePlayback = onTogglePlayback,
                                onNext = onNextAyah,
                                onPrevious = onPreviousAyah,
                                onSeek = onSeek,
                                onRepeatChange = onRepeatChange,
                                onReciterSelected = onReciterSelected,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderEmptyState() {
    Box(
        Modifier
            .fillMaxSize()
            .padding(NoorSpacing.lg)
            .testTag("reader_empty"),
        contentAlignment = Alignment.Center,
    ) {
        NoorEmptyState(
            icon = NoorIcons.Book,
            title = stringResource(R.string.quran_reader_empty_title),
            description = stringResource(R.string.quran_reader_empty_body),
        )
    }
}

@Composable
private fun ReaderErrorState(
    error: QuranReaderError,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .weight(1f)
                .testTag("reader_error"),
            contentAlignment = Alignment.Center,
        ) {
            NoorEmptyState(
                icon = NoorIcons.Book,
                title = stringResource(R.string.quran_reader_error_title),
                description = stringResource(readerErrorDescription(error)),
            )
        }
        NoorSecondaryButton(
            text = stringResource(R.string.action_retry),
            onClick = onRetry,
            modifier = Modifier.padding(horizontal = NoorSpacing.xl),
        )
    }
}

private fun readerErrorDescription(error: QuranReaderError): Int = when (error) {
    QuranReaderError.InvalidSurahNumber -> R.string.quran_reader_invalid_body
    QuranReaderError.SurahNotFound -> R.string.quran_reader_not_found_body
    QuranReaderError.NoAyahs -> R.string.quran_reader_empty_body
    QuranReaderError.LoadFailed -> R.string.quran_reader_error_load_body
}

@Composable
private fun ColumnScope.ReaderContent(
    state: QuranReaderUiState.Ready,
    listState: LazyListState,
    onAyahClick: (Int) -> Unit,
    onBookmarkClick: (Ayah) -> Unit,
    onPlayAyah: (Ayah) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .testTag("ayah_list"),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(
            start = NoorSpacing.lg,
            end = NoorSpacing.lg,
            top = NoorSpacing.xs,
            bottom = NoorSpacing.xxl + 60.dp,
        ),
    ) {
        item(key = "surah_header") {
            ReaderHeader(surah = state.surah)
        }
        itemsIndexed(
            items = state.ayahs,
            key = { _, ayah -> ayah.globalAyahNumber },
        ) { index, ayah ->
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AyahItem(
                    ayah = ayah,
                    isCurrent = index == state.currentIndex,
                    isBookmarked = ayah.ayahNumberInSurah in state.bookmarkedAyahNumbers,
                    isPlaying = state.audio?.let { playback ->
                        playback.isPlaying &&
                            playback.currentAyah?.globalAyahNumber == ayah.globalAyahNumber
                    } ?: false,
                    onClick = { onAyahClick(index) },
                    onBookmarkClick = { onBookmarkClick(ayah) },
                    onPlayClick = { onPlayAyah(ayah) },
                )
            }
        }
        item(key = "source_attribution") {
            SourceAttribution()
        }
    }
}

@Composable
private fun ReaderHeader(surah: Surah) {
    val colors = NoorDesign.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = NoorSpacing.md, bottom = NoorSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NoorText(
            text = surah.nameArabic,
            style = NoorDesign.type.largeTitle.copy(textDirection = TextDirection.Rtl),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.size(4.dp))
        NoorText(
            text = surah.nameTransliteration,
            style = NoorDesign.type.footnote,
            color = colors.accent,
            textAlign = TextAlign.Center,
        )
        NoorText(
            text = surah.nameEnglish,
            style = NoorDesign.type.caption,
            color = colors.textTertiary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.size(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NoorText(
                text = stringResource(R.string.quran_ayah_count_fmt, surah.ayahCount),
                style = NoorDesign.type.caption,
                color = colors.textTertiary,
            )
            NoorText(
                text = stringResource(surah.revelationType.labelRes()),
                style = NoorDesign.type.caption,
                color = colors.textTertiary,
            )
        }
        Spacer(Modifier.size(NoorSpacing.md))
        OrnamentalRule(
            Modifier
                .fillMaxWidth(0.5f)
                .size(width = 140.dp, height = 18.dp),
        )
    }
}

@Composable
private fun AyahItem(
    ayah: Ayah,
    isCurrent: Boolean,
    isBookmarked: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onPlayClick: () -> Unit,
) {
    val colors = NoorDesign.colors
    val currentLabel = stringResource(R.string.quran_reader_current_ayah)
    val bookmarkLabel = stringResource(
        if (isBookmarked) R.string.quran_reader_bookmark_remove else R.string.quran_reader_bookmark_add,
    )
    val playLabel = stringResource(
        if (isPlaying) R.string.quran_audio_pause else R.string.quran_audio_play,
    )
    val accessibilityLabel = stringResource(
        R.string.quran_reader_ayah_accessibility_fmt,
        ayah.ayahNumberInSurah,
        ayah.textUthmani,
    )
    val ayahNumberLabel = stringResource(R.string.quran_ayah_number_fmt, ayah.ayahNumberInSurah)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ayah_row_${ayah.ayahNumberInSurah}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isCurrent) colors.primarySoft.copy(alpha = 0.55f) else androidx.compose.ui.graphics.Color.Transparent,
                    RoundedCornerShape(22.dp),
                )
                .noorPressable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 16.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = accessibilityLabel
                },
        ) {
            NoorText(
                text = ayah.textUthmani,
                style = NoorDesign.type.quranArabic.copy(textDirection = TextDirection.Rtl),
                color = colors.textPrimary,
                textAlign = TextAlign.Start,
            )

            Spacer(Modifier.size(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(colors.accentSoft, CircleShape)
                        .clearAndSetSemantics {
                            contentDescription = ayahNumberLabel
                            this.stateDescription = if (isCurrent) currentLabel else ""
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    NoorText(
                        text = ayah.ayahNumberInSurah.toString(),
                        style = NoorDesign.type.caption.copy(letterSpacing = 0.sp),
                        color = colors.onAccentSoft,
                    )
                }
                if (ayah.hasSajdah) {
                    NoorText(
                        text = stringResource(R.string.quran_sajda),
                        style = NoorDesign.type.caption,
                        color = colors.accent,
                    )
                }
                Spacer(Modifier.weight(1f))
                AnimatedVisibility(
                    visible = isCurrent,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        NoorIconButton(
                            icon = if (isBookmarked) NoorIcons.BookmarkFilled else NoorIcons.Bookmark,
                            contentDescription = bookmarkLabel,
                            onClick = onBookmarkClick,
                            tint = if (isBookmarked) colors.primary else colors.textSecondary,
                            size = 38.dp,
                            modifier = Modifier
                                .testTag("ayah_bookmark_${ayah.ayahNumberInSurah}")
                                .semantics { contentDescription = bookmarkLabel },
                        )
                        NoorIconButton(
                            icon = if (isPlaying) NoorIcons.Pause else NoorIcons.Play,
                            contentDescription = playLabel,
                            onClick = onPlayClick,
                            tint = colors.primary,
                            size = 38.dp,
                            modifier = Modifier
                                .testTag("ayah_play_${ayah.ayahNumberInSurah}")
                                .semantics { contentDescription = playLabel },
                        )
                    }
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp)
                .size(width = 1.dp, height = 0.8.dp)
                .background(colors.separator.copy(alpha = 0.6f)),
        )
    }
}

@Composable
private fun SourceAttribution() {
    val colors = NoorDesign.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = NoorSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        NoorText(
            text = stringResource(R.string.quran_source_attribution),
            style = NoorDesign.type.caption,
            color = colors.textTertiary,
            textAlign = TextAlign.Center,
        )
        NoorText(
            text = stringResource(R.string.quran_source_copyright),
            style = NoorDesign.type.caption,
            color = colors.textTertiary.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
        )
    }
}

private fun RevelationType.labelRes(): Int = when (this) {
    RevelationType.MECCAN -> R.string.quran_revelation_meccan
    RevelationType.MEDINAN -> R.string.quran_revelation_medinan
}

/**
 * Remembers that POST_NOTIFICATIONS has already been asked for in this process.
 */
private object NotificationPermissionAsked {
    var value: Boolean = false
}
