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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.quran.Ayah
import dz.techvision.noor.domain.model.quran.Surah
import dz.techvision.noor.services.ServiceLocator
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorAuroraBackground
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorEmptyState
import dz.techvision.noor.ui.design.NoorIconButton
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorSecondaryButton
import dz.techvision.noor.ui.design.NoorSpinner
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.NoorTextField
import dz.techvision.noor.ui.design.NoorTopBar

/**
 * Offline search over the bundled FTS index. Nothing is uploaded and no
 * network call is made; the only input is the user's own query.
 */
@Composable
fun QuranSearchScreen(
    onBack: () -> Unit,
    onOpenAyah: (surahNumber: Int, ayahNumberInSurah: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: QuranSearchViewModel = viewModel {
        QuranSearchViewModel(repository = ServiceLocator.quranRepository)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("quran_search_screen"),
    ) {
        NoorAuroraBackground()
        Column(Modifier.fillMaxSize()) {
            NoorTopBar(
                title = stringResource(R.string.quran_search_title),
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NoorSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NoorTextField(
                    value = query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = stringResource(R.string.quran_search_hint),
                    leadingIcon = NoorIcons.Search,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    trailing = {
                        if (query.isNotEmpty()) {
                            NoorIconButton(
                                icon = NoorIcons.Close,
                                contentDescription = stringResource(R.string.quran_search_clear),
                                onClick = viewModel::clear,
                                size = 34.dp,
                                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                                modifier = Modifier.testTag("search_clear_button"),
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("search_input")
                        .semantics { contentDescription = query },
                )
            }

            Spacer(Modifier.size(NoorSpacing.md))

            when (val current = state) {
                QuranSearchUiState.Prompt -> Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(NoorSpacing.lg)
                        .testTag("search_prompt"),
                    contentAlignment = Alignment.Center,
                ) {
                    NoorEmptyState(
                        icon = NoorIcons.Search,
                        title = stringResource(R.string.quran_search_title),
                        description = stringResource(R.string.quran_search_prompt_body),
                    )
                }

                QuranSearchUiState.Loading -> Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("search_loading"),
                    contentAlignment = Alignment.Center,
                ) { NoorSpinner(size = 28.dp) }

                is QuranSearchUiState.Failed -> Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(NoorSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    NoorEmptyState(
                        icon = NoorIcons.Search,
                        title = stringResource(R.string.quran_search_error_title),
                        description = stringResource(R.string.quran_search_error_body),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("search_error"),
                    )
                    NoorSecondaryButton(
                        text = stringResource(R.string.action_retry),
                        onClick = viewModel::retry,
                    )
                }

                is QuranSearchUiState.Results -> {
                    if (current.results.isEmpty()) {
                        Box(
                            Modifier
                                .weight(1f)
                                .padding(NoorSpacing.lg)
                                .testTag("search_empty"),
                            contentAlignment = Alignment.Center,
                        ) {
                            NoorEmptyState(
                                icon = NoorIcons.Search,
                                title = stringResource(R.string.quran_search_empty_title),
                                description = stringResource(
                                    R.string.quran_search_empty_body,
                                    current.query,
                                ),
                            )
                        }
                    } else {
                        NoorText(
                            text = stringResource(
                                R.string.quran_search_results_count_fmt,
                                current.results.size,
                            ),
                            style = NoorDesign.type.caption,
                            color = NoorDesign.colors.textTertiary,
                            modifier = Modifier
                                .padding(horizontal = NoorSpacing.lg)
                                .testTag("search_result_count"),
                        )
                        Spacer(Modifier.size(NoorSpacing.xs))
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("search_results"),
                            verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                            contentPadding = PaddingValues(
                                start = NoorSpacing.lg,
                                end = NoorSpacing.lg,
                                bottom = NoorSpacing.xxl,
                            ),
                        ) {
                            items(items = current.results, key = { it.globalAyahNumber }) { ayah ->
                                SearchResultRow(
                                    ayah = ayah,
                                    surah = surahs[ayah.surahNumber],
                                    onClick = {
                                        onOpenAyah(ayah.surahNumber, ayah.ayahNumberInSurah)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    ayah: Ayah,
    surah: Surah?,
    onClick: () -> Unit,
) {
    val colors = NoorDesign.colors
    val surahLabel = surah?.nameTransliteration ?: ayah.surahNumber.toString()
    val accessibility = stringResource(
        R.string.quran_search_result_accessibility_fmt,
        surahLabel,
        ayah.ayahNumberInSurah,
    )
    GlassPane(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_result_${ayah.globalAyahNumber}")
            .semantics(mergeDescendants = true) { contentDescription = accessibility },
        shape = RoundedCornerShape(20.dp),
        elevated = false,
        onClick = onClick,
    ) {
        Column(Modifier.padding(NoorSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                NoorText(
                    text = surah?.nameArabic ?: surahLabel,
                    style = NoorDesign.type.footnote.copy(textDirection = TextDirection.Rtl),
                    color = colors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                NoorText(
                    text = stringResource(R.string.quran_ayah_number_fmt, ayah.ayahNumberInSurah),
                    style = NoorDesign.type.caption,
                    color = colors.textTertiary,
                )
            }
            Spacer(Modifier.size(6.dp))
            NoorText(
                text = ayah.textUthmani,
                style = NoorDesign.type.quranArabic.copy(
                    fontSize = 20.sp,
                    lineHeight = 34.sp,
                    textDirection = TextDirection.Rtl,
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Start,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
