package dz.techvision.noor.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dz.techvision.noor.R
import dz.techvision.noor.navigation.NoorDestinations
import dz.techvision.noor.presentation.common.LocationPermissionUiState
import dz.techvision.noor.presentation.common.NoorFormatters
import dz.techvision.noor.presentation.common.labelRes
import dz.techvision.noor.presentation.prayer.NextPrayerUi
import dz.techvision.noor.presentation.prayer.PrayerUiState
import dz.techvision.noor.presentation.prayer.PrayerViewModel
import dz.techvision.noor.presentation.quran.labelRes
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.HeroPane
import dz.techvision.noor.ui.design.LocalNoorContentColor
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIconButton
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorLockup
import dz.techvision.noor.ui.design.NoorScreen
import dz.techvision.noor.ui.design.NoorSectionHeader
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.NoorTextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The NOOR dashboard.
 *
 * Reading order is the whole design: the brand lockup, then one emerald hero
 * carrying the only time-sensitive thing on the screen — the next prayer and
 * its countdown — then a quiet grid of destinations, then whatever the reader
 * is in the middle of. Nothing below the hero competes with it.
 */
@Composable
fun HomeScreen(
    prayerViewModel: PrayerViewModel,
    onOpenDestination: (String) -> Unit,
    modifier: Modifier = Modifier,
    quran: HomeQuranUiState? = null,
    onTogglePlayback: () -> Unit = {},
    practice: HomePracticeUiState? = null,
) {
    val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
    val next by prayerViewModel.nextPrayer.collectAsStateWithLifecycle()

    NoorScreen(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.lg),
    ) {
        HomeHeader(onOpenSettings = { onOpenDestination(NoorDestinations.SETTINGS) })

        HomeHero(
            state = prayerState,
            next = next,
            onOpen = { onOpenDestination(NoorDestinations.PRAYER) },
        )

        HomeQuickAccess(onOpenDestination = onOpenDestination)

        if (quran != null) {
            HomeQuranSection(
                state = quran,
                onContinueReading = { target ->
                    onOpenDestination(
                        NoorDestinations.quranAyahRoute(
                            surahNumber = target.surahNumber,
                            ayahNumberInSurah = target.ayahNumberInSurah,
                        ),
                    )
                },
                onTogglePlayback = onTogglePlayback,
            )
        }

        if (practice != null) {
            HomePracticeSection(
                state = practice,
                onOpenAthkar = { onOpenDestination(NoorDestinations.ATHKAR) },
                onOpenTasbih = { onOpenDestination(NoorDestinations.TASBIH) },
            )
        }

        HomeDailySection()
    }
}

@Composable
private fun HomeHeader(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = NoorSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NoorLockup(
            modifier = Modifier.weight(1f),
            tagline = stringResource(R.string.home_header_tagline),
        )
        NoorIconButton(
            icon = NoorIcons.Settings,
            contentDescription = stringResource(R.string.nav_settings),
            onClick = onOpenSettings,
        )
    }
}

/**
 * The hero pane. Its light comes from the top-right, so the eye lands on the
 * countdown first and the location last.
 */
@Composable
private fun HomeHero(
    state: PrayerUiState,
    next: NextPrayerUi,
    onOpen: () -> Unit,
) {
    val colors = NoorDesign.colors
    HeroPane(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_prayer_card"),
        onClick = onOpen,
    ) {
        Column(Modifier.padding(NoorSpacing.xl)) {
            NoorText(
                text = stringResource(R.string.home_greeting),
                style = NoorDesign.type.subheadline,
                color = colors.onHero.copy(alpha = 0.78f),
                modifier = Modifier.testTag("home_greeting"),
            )

            Spacer(Modifier.size(NoorSpacing.md))

            when {
                state.permission != LocationPermissionUiState.GRANTED &&
                    state.locationMode != dz.techvision.noor.domain.model.LocationMode.MANUAL -> {
                    NoorText(
                        text = stringResource(R.string.home_prayer_enable_hint),
                        style = NoorDesign.type.body,
                        color = colors.onHero,
                    )
                }

                next is NextPrayerUi.Ready -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            NoorText(
                                text = stringResource(R.string.prayer_next_title),
                                style = NoorDesign.type.caption,
                                color = colors.heroAccent,
                            )
                            Spacer(Modifier.size(6.dp))
                            NoorText(
                                text = stringResource(next.prayer.labelRes),
                                style = NoorDesign.type.title1,
                                color = colors.onHero,
                                maxLines = 1,
                            )
                        }
                        NoorText(
                            text = NoorFormatters.prayerTime(next.time),
                            style = NoorDesign.type.numeric.copy(
                                fontSize = NoorDesign.type.numeric.fontSize * 0.92f,
                            ),
                            color = colors.onHero,
                        )
                    }

                    Spacer(Modifier.size(NoorSpacing.md))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                    ) {
                        Box(
                            Modifier
                                .widthIn(min = 0.dp)
                                .padding(end = 2.dp)
                                .testTag("home_prayer_countdown"),
                        ) {
                            CountdownPill(
                                text = NoorFormatters.countdown(next.remaining),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        state.locationLabel?.let { label -> LocationChip(label) }
                    }
                }

                else -> {
                    NoorText(
                        text = stringResource(
                            if (state.isLocating) {
                                R.string.prayer_loading
                            } else {
                                R.string.home_prayer_fallback
                            },
                        ),
                        style = NoorDesign.type.body,
                        color = colors.onHero.copy(alpha = 0.85f),
                        modifier = Modifier.testTag("home_prayer_countdown"),
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownPill(text: String) {
    val colors = NoorDesign.colors
    Row(
        modifier = Modifier
            .padding(vertical = 1.dp)
            .then(Modifier)
            .padding(0.dp)
            .widthIn(min = 96.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.08f),
                        ),
                    ),
                    CircleShape,
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            NoorText(
                text = text,
                style = NoorDesign.type.footnote,
                color = colors.onHero,
            )
        }
    }
}

@Composable
private fun LocationChip(label: String) {
    val colors = NoorDesign.colors
    Row(
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.10f), CircleShape)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        NoorIcon(
            icon = NoorIcons.Location,
            contentDescription = null,
            tint = colors.heroAccent,
            size = 13.dp,
        )
        NoorText(
            text = label,
            style = NoorDesign.type.caption,
            color = colors.onHero.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Section label + a two-by-two grid of destinations. */
@Composable
private fun HomeQuickAccess(onOpenDestination: (String) -> Unit) {
    Column {
        NoorSectionHeader(
            title = stringResource(R.string.home_quick_access),
            trailing = {
                NoorTextButton(
                    text = stringResource(R.string.prayer_title),
                    onClick = { onOpenDestination(NoorDestinations.PRAYER) },
                )
            },
        )
        Spacer(Modifier.size(NoorSpacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
            QuickTile(
                title = stringResource(R.string.nav_quran),
                caption = stringResource(R.string.quran_subtitle),
                icon = NoorIcons.Book,
                onClick = { onOpenDestination(NoorDestinations.QURAN) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_quran"),
            )
            QuickTile(
                title = stringResource(R.string.nav_athkar),
                caption = stringResource(R.string.home_practice_title),
                icon = NoorIcons.Sparkle,
                onClick = { onOpenDestination(NoorDestinations.ATHKAR) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_athkar"),
            )
        }
        Spacer(Modifier.size(NoorSpacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
            QuickTile(
                title = stringResource(R.string.nav_qibla),
                caption = stringResource(R.string.qibla_subtitle),
                icon = NoorIcons.Compass,
                onClick = { onOpenDestination(NoorDestinations.QIBLA) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_qibla"),
            )
            QuickTile(
                title = stringResource(R.string.tasbih_title),
                caption = stringResource(R.string.tasbih_target_title),
                icon = NoorIcons.Beads,
                onClick = { onOpenDestination(NoorDestinations.TASBIH) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_tasbih"),
            )
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    caption: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorDesign.colors
    GlassPane(modifier = modifier, onClick = onClick) {
        Column(Modifier.padding(NoorSpacing.md)) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(colors.primarySoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                NoorIcon(icon, null, tint = colors.onPrimarySoft, size = 20.dp)
            }
            Spacer(Modifier.size(NoorSpacing.sm))
            NoorText(
                text = title,
                style = NoorDesign.type.headline,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            NoorText(
                text = caption,
                style = NoorDesign.type.caption,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HomeQuranSection(
    state: HomeQuranUiState,
    onContinueReading: (ContinueReadingTarget) -> Unit,
    onTogglePlayback: () -> Unit,
) {
    val target = state.continueReading
    val nowPlaying = state.nowPlaying
    if (target == null && nowPlaying == null) return

    val colors = NoorDesign.colors

    Column {
        NoorSectionHeader(title = stringResource(R.string.home_continue_reading))
        Spacer(Modifier.size(NoorSpacing.sm))

        if (target != null) {
            val surahLabel = target.surah?.nameTransliteration ?: target.surahNumber.toString()
            GlassPane(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_continue_reading"),
                onClick = { onContinueReading(target) },
            ) {
                Row(
                    Modifier.padding(NoorSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .background(
                                Brush.linearGradient(listOf(colors.primary, colors.heroBottom)),
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        NoorIcon(
                            NoorIcons.Book,
                            null,
                            tint = colors.onPrimary,
                            size = 20.dp,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        NoorText(
                            text = target.surah?.nameArabic ?: surahLabel,
                            style = NoorDesign.type.title3,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        NoorText(
                            text = stringResource(
                                R.string.home_continue_reading_fmt,
                                surahLabel,
                                target.ayahNumberInSurah,
                            ),
                            style = NoorDesign.type.subheadline,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                    NoorIcon(
                        NoorIcons.ChevronRight,
                        null,
                        tint = colors.textTertiary,
                        size = 16.dp,
                    )
                }
            }
            if (nowPlaying != null) Spacer(Modifier.size(NoorSpacing.sm))
        }

        if (nowPlaying != null) {
            val reciterName = stringResource(nowPlaying.reciterNameKey.labelRes)
            val playLabel = stringResource(
                if (nowPlaying.isPlaying) R.string.quran_audio_pause else R.string.quran_audio_play,
            )
            GlassPane(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_now_playing"),
            ) {
                Row(
                    Modifier.padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .background(colors.accentSoft, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        NoorIcon(
                            if (nowPlaying.isPlaying) NoorIcons.Pause else NoorIcons.Play,
                            null,
                            tint = colors.onAccentSoft,
                            size = 16.dp,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        NoorText(
                            text = stringResource(
                                R.string.home_now_playing_fmt,
                                reciterName,
                                nowPlaying.ayahNumberInSurah,
                            ),
                            style = NoorDesign.type.footnote,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        NoorText(
                            text = stringResource(R.string.quran_audio_streaming_note),
                            style = NoorDesign.type.caption,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    NoorIconButton(
                        icon = if (nowPlaying.isPlaying) NoorIcons.Pause else NoorIcons.Play,
                        contentDescription = playLabel,
                        onClick = onTogglePlayback,
                        tint = colors.primary,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("home_now_playing_toggle")
                            .semantics { contentDescription = playLabel },
                    )
                }
            }
        }
    }
}

@Composable
private fun HomePracticeSection(
    state: HomePracticeUiState,
    onOpenAthkar: () -> Unit,
    onOpenTasbih: () -> Unit,
) {
    if (!state.hasContent && state.tasbih.totalCount == 0) return

    Column {
        NoorSectionHeader(title = stringResource(R.string.home_practice_title))
        Spacer(Modifier.size(NoorSpacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
            if (state.hasContent) {
                PracticeTile(
                    label = stringResource(R.string.nav_athkar),
                    value = stringResource(
                        R.string.home_practice_athkar_fmt,
                        state.completedDhikr,
                        state.totalDhikr,
                    ),
                    icon = NoorIcons.Sparkle,
                    onClick = onOpenAthkar,
                    testTag = "home_practice_athkar",
                    modifier = Modifier.weight(1f),
                )
            }
            if (state.tasbih.totalCount > 0) {
                PracticeTile(
                    label = stringResource(R.string.tasbih_title),
                    value = stringResource(
                        R.string.home_practice_tasbih_fmt,
                        state.tasbih.count,
                        state.tasbih.target,
                    ),
                    icon = NoorIcons.Beads,
                    onClick = onOpenTasbih,
                    testTag = "home_practice_tasbih",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PracticeTile(
    label: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val colors = NoorDesign.colors
    GlassPane(
        modifier = modifier.testTag(testTag),
        onClick = onClick,
        elevated = false,
    ) {
        Column(Modifier.padding(NoorSpacing.md)) {
            NoorIcon(icon, null, tint = colors.primary, size = 18.dp)
            Spacer(Modifier.size(10.dp))
            NoorText(
                text = value,
                style = NoorDesign.type.title3,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            NoorText(
                text = label,
                style = NoorDesign.type.caption,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HomeDailySection() {
    Column {
        NoorSectionHeader(title = stringResource(R.string.home_daily))
        Spacer(Modifier.size(NoorSpacing.sm))
        DailyCard(
            title = stringResource(R.string.daily_verse_title),
            body = stringResource(R.string.daily_verse_placeholder),
            icon = NoorIcons.Sunrise,
        )
        Spacer(Modifier.size(NoorSpacing.sm))
        DailyCard(
            title = stringResource(R.string.daily_dhikr_title),
            body = stringResource(R.string.daily_dhikr_placeholder),
            icon = NoorIcons.Sparkle,
        )
    }
}

/**
 * The quietest surface on the screen: translucent, no shadow, so a
 * not-yet-populated section reads as calm rather than broken.
 */
@Composable
private fun DailyCard(title: String, body: String, icon: ImageVector) {
    val colors = NoorDesign.colors
    GlassPane(
        modifier = Modifier.fillMaxWidth(),
        tint = colors.glassTint.copy(alpha = 0.45f),
        elevated = false,
    ) {
        Row(
            Modifier
                .padding(NoorSpacing.md)
                .widthIn(max = NoorSpacing.readingMax),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
        ) {
            NoorIcon(icon, null, tint = colors.accent, size = 18.dp)
            Column {
                NoorText(
                    text = title,
                    style = NoorDesign.type.footnote,
                    color = colors.textSecondary,
                )
                NoorText(
                    text = body,
                    style = NoorDesign.type.subheadline,
                    color = colors.textPrimary,
                )
            }
        }
    }
}
