package dz.techvision.noor.presentation.prayer

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.DailyPrayerSchedule
import dz.techvision.noor.domain.model.LocationMode
import dz.techvision.noor.domain.model.PrayerErrorKind
import dz.techvision.noor.domain.model.PrayerName
import dz.techvision.noor.presentation.common.LocationPermissionUiState
import dz.techvision.noor.presentation.common.NoorFormatters
import dz.techvision.noor.presentation.common.labelRes
import dz.techvision.noor.ui.components.NoorEmptyState
import dz.techvision.noor.ui.components.NoorGlassCard
import dz.techvision.noor.ui.components.NoorHeroCard
import dz.techvision.noor.ui.components.NoorIslamicMotif
import dz.techvision.noor.ui.components.NoorLocationPermissionCard
import dz.techvision.noor.ui.components.NoorPrimaryButton
import dz.techvision.noor.ui.components.NoorScreenContainer
import dz.techvision.noor.ui.components.NoorSectionTitle
import dz.techvision.noor.ui.components.heroAccent
import dz.techvision.noor.ui.theme.NoorDimens
import dz.techvision.noor.ui.theme.noorCaption
import dz.techvision.noor.ui.theme.noorDisplay
import dz.techvision.noor.ui.theme.noorLabel
import dz.techvision.noor.ui.theme.noorLargeTitle
import dz.techvision.noor.ui.theme.noorSecondary
import dz.techvision.noor.ui.theme.noorTitle
import java.time.LocalDate
import dz.techvision.noor.ui.fluent.*

/**
 * Prayer Times destination. [PrayerScreen] wires the shared activity-scoped
 * ViewModel + Android permission machinery; [PrayerScreenContent] is the
 * stateless, testable body.
 *
 * Visually the screen is anchored on one premium blue hero — the next prayer
 * and its countdown — because that is the only time-sensitive number here.
 * Everything else (date, location, the full day list) is quiet by comparison.
 */
@Composable
fun PrayerScreen(
    viewModel: PrayerViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val next by viewModel.nextPrayer.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) viewModel.onPermissionGranted() else viewModel.onPermissionDenied()
    }

    val openAppSettings: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )
        runCatching { context.startActivity(intent) }
    }

    // Re-syncs permission and data on every resume, which is what makes
    // returning from the system Settings screen (after granting location
    // there) pick the new grant up. A composition-scoped effect would not
    // fire, because composition survives the Activity being backgrounded.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenEntered() }

    PrayerScreenContent(
        state = state,
        next = next,
        onGrant = {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ),
            )
        },
        onRetry = viewModel::retry,
        onOpenSettings = openAppSettings,
        modifier = modifier,
    )
}

@Composable
private fun PrayerScreenContent(
    state: PrayerUiState,
    next: NextPrayerUi,
    onGrant: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NoorScreenContainer(modifier = modifier.testTag("prayer_screen")) {
        if (state.permission == LocationPermissionUiState.GRANTED ||
            state.locationMode == LocationMode.MANUAL
        ) {
            PrayerContent(state, next, onRetry)
        } else {
            PrayerHeader(state)
            NoorLocationPermissionCard(
                permission = state.permission,
                body = stringResource(R.string.location_permission_body_prayer),
                onGrant = onGrant,
                onOpenSettings = onOpenSettings,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PrayerContent(state: PrayerUiState, next: NextPrayerUi, onRetry: () -> Unit) {
    PrayerHeader(state)

    PrayerLocationRow(state)

    when (val schedule = state.schedule) {
        PrayerScheduleUi.Idle -> Unit

        is PrayerScheduleUi.Failed -> {
            NoorEmptyState(
                icon = Icons.Rounded.Schedule,
                title = stringResource(R.string.prayer_error_title),
                description = stringResource(schedule.kind.descriptionRes()),
            )
            NoorPrimaryButton(
                text = stringResource(R.string.action_retry),
                onClick = onRetry,
            )
        }

        is PrayerScheduleUi.Loading -> {
            if (schedule.cached == null) {
                PrayerLoadingCard()
            } else {
                PrayerScheduleBlock(schedule.cached, null, next, fromCache = true)
            }
        }

        is PrayerScheduleUi.Ready ->
            PrayerScheduleBlock(schedule.today, schedule.tomorrow, next, fromCache = schedule.fromCache)
    }
}

/**
 * Screen title, Gregorian date, and the Hijri date as a small gold-accented
 * line. The gold is decorative only — it is never the sole carrier of meaning.
 */
@Composable
private fun PrayerHeader(state: PrayerUiState) {
    val schedule = when (val s = state.schedule) {
        is PrayerScheduleUi.Ready -> s.today
        is PrayerScheduleUi.Loading -> s.cached
        else -> null
    }
    val hijri = schedule?.hijriReadable
    val displayDate = schedule?.date ?: LocalDate.now()

    Column(modifier = Modifier.fillMaxWidth()) {
        FluentText(
            text = stringResource(R.string.prayer_title),
            style = FluentTheme.typography.noorLargeTitle,
            color = FluentTheme.colors.onSurface,
        )
        Spacer(Modifier.size(NoorDimens.Xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FluentText(
                text = NoorFormatters.date(displayDate),
                style = FluentTheme.typography.noorSecondary,
                color = FluentTheme.colors.onSurfaceVariant,
            )
            if (hijri != null) {
                Spacer(Modifier.width(NoorDimens.Sm))
                FluentText(
                    text = "·",
                    style = FluentTheme.typography.noorSecondary,
                    color = FluentTheme.colors.outline,
                )
                Spacer(Modifier.width(NoorDimens.Sm))
                FluentText(
                    text = hijri,
                    style = FluentTheme.typography.noorCaption,
                    color = FluentTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The resolved location, presented as a quiet chip rather than a bare row. */
@Composable
private fun PrayerLocationRow(state: PrayerUiState) {
    val label = when {
        state.isLocating -> stringResource(R.string.prayer_detecting_location)
        !state.locationLabel.isNullOrBlank() -> state.locationLabel!!
        else -> stringResource(R.string.location_city_unknown)
    }
    FluentSurface(
        shape = FluentTheme.shapes.extraLarge,
        color = FluentTheme.colors.surfaceContainerLow,
        contentColor = FluentTheme.colors.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = NoorDimens.Md, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
        ) {
            FluentIcon(
                imageVector = Icons.Rounded.Place,
                contentDescription = null,
                tint = FluentTheme.colors.primary,
                modifier = Modifier.size(NoorDimens.Icon),
            )
            FluentText(
                text = label,
                style = FluentTheme.typography.noorSecondary,
                color = FluentTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PrayerScheduleBlock(
    today: DailyPrayerSchedule,
    tomorrow: DailyPrayerSchedule?,
    next: NextPrayerUi,
    fromCache: Boolean,
) {
    val nextReady = next as? NextPrayerUi.Ready

    if (nextReady != null) {
        NextPrayerHero(next = nextReady)
    }

    Spacer(Modifier.size(NoorDimens.Md))

    if (fromCache) {
        OfflineBadge()
        Spacer(Modifier.size(NoorDimens.Md))
    }

    PrayerListCard(schedule = today, next = nextReady)

    Spacer(Modifier.size(NoorDimens.Sm))
    FluentText(
        text = stringResource(R.string.prayer_source),
        style = FluentTheme.typography.noorCaption,
        color = FluentTheme.colors.outline,
    )
}

/** Shown when the schedule is being served from the on-device cache. */
@Composable
private fun OfflineBadge() {
    FluentSurface(
        shape = FluentTheme.shapes.extraLarge,
        color = FluentTheme.colors.surfaceContainerLow,
        contentColor = FluentTheme.colors.onSurfaceVariant,
        modifier = Modifier.testTag("prayer_offline_badge"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = NoorDimens.Md, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
        ) {
            FluentIcon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = FluentTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(NoorDimens.Md),
            )
            FluentText(
                text = stringResource(R.string.prayer_offline_badge),
                style = FluentTheme.typography.noorCaption,
                color = FluentTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PrayerLoadingCard() {
    NoorGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_loading"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            FluentCircularProgressIndicator(
                modifier = Modifier.size(NoorDimens.Xl),
                color = FluentTheme.colors.primary,
                strokeWidth = 3.dp,
            )
            Spacer(Modifier.size(NoorDimens.Md))
            FluentText(
                text = stringResource(R.string.prayer_loading),
                style = FluentTheme.typography.noorSecondary,
                color = FluentTheme.colors.onSurfaceVariant,
            )
        }
    }
}

/**
 * The premium centrepiece: a deep blue gradient carrying the next prayer, its
 * time, and the live countdown. White type on this gradient clears WCAG AA
 * comfortably; the countdown sits in a translucent pill so it reads as a
 * distinct, glanceable number.
 */
@Composable
private fun NextPrayerHero(next: NextPrayerUi.Ready) {
    NoorHeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_next_card"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(NoorDimens.Lg),
    ) {
        Box {
            NoorIslamicMotif(
                modifier = Modifier.matchParentSize(),
                color = Color.White,
                alpha = 0.07f,
            )
            Column {
                FluentText(
                    text = stringResource(R.string.prayer_next_title),
                    style = FluentTheme.typography.noorLabel,
                    color = heroAccent(),
                )
                Spacer(Modifier.size(NoorDimens.Md))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FluentText(
                        text = stringResource(next.prayer.labelRes),
                        style = FluentTheme.typography.noorDisplay,
                        color = Color.White,
                    )
                    FluentText(
                        text = NoorFormatters.prayerTime(next.time),
                        style = FluentTheme.typography.displaySmall,
                        color = Color.White,
                    )
                }

                Spacer(Modifier.size(NoorDimens.Md))

                FluentSurface(
                    shape = FluentTheme.shapes.extraLarge,
                    color = Color.White.copy(alpha = 0.12f),
                    contentColor = Color.White,
                ) {
                    FluentText(
                        text = stringResource(
                            R.string.prayer_remaining_fmt,
                            NoorFormatters.countdown(next.remaining),
                        ),
                        style = FluentTheme.typography.noorLabel,
                        color = Color.White,
                        modifier = Modifier
                            .padding(horizontal = NoorDimens.Md, vertical = 7.dp)
                            .testTag("prayer_countdown"),
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerListCard(schedule: DailyPrayerSchedule, next: NextPrayerUi.Ready?) {
    Column {
        NoorSectionTitle(
            title = stringResource(R.string.prayer_list_title),
            icon = Icons.Rounded.Schedule,
        )
        Spacer(Modifier.size(NoorDimens.Md))
        NoorGlassCard(
            onClick = null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("prayer_list"),
        ) {
            Column {
                PrayerName.entries.forEachIndexed { index, name ->
                    val time = schedule.prayers.firstOrNull { it.prayer == name }?.time
                    val isNext = next != null && next.prayer == name && next.date == schedule.date
                    PrayerRow(
                        name = name,
                        time = time?.let { NoorFormatters.prayerTime(it) } ?: "--:--",
                        isNext = isNext,
                    )
                    if (index < PrayerName.entries.lastIndex) {
                        Spacer(Modifier.size(NoorDimens.Sm))
                    }
                }
            }
        }
    }
}

/**
 * One prayer in the day list. The upcoming prayer is marked by a solid blue
 * dot, blue time and a small "next" pill rather than a heavy background fill,
 * which keeps the list calm.
 */
@Composable
private fun PrayerRow(name: PrayerName, time: String, isNext: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_row_${name.apiKey}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NoorDimens.Sm + 2.dp),
    ) {
        FluentIcon(
            imageVector = Icons.Rounded.Diamond,
            contentDescription = null,
            tint = if (isNext) {
                FluentTheme.colors.primary
            } else {
                FluentTheme.colors.outlineVariant
            },
            modifier = Modifier.size(NoorDimens.Sm),
        )
        FluentText(
            text = stringResource(name.labelRes),
            style = FluentTheme.typography.noorTitle,
            color = FluentTheme.colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (isNext) {
            FluentSurface(
                shape = FluentTheme.shapes.extraLarge,
                color = FluentTheme.colors.primaryContainer,
                contentColor = FluentTheme.colors.onPrimaryContainer,
            ) {
                FluentText(
                    text = stringResource(R.string.prayer_next_pill),
                    style = FluentTheme.typography.labelSmall,
                    color = FluentTheme.colors.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = NoorDimens.Sm, vertical = 3.dp),
                )
            }
            Spacer(Modifier.size(NoorDimens.Xs))
        }
        FluentText(
            text = time,
            style = FluentTheme.typography.noorTitle,
            color = if (isNext) {
                FluentTheme.colors.primary
            } else {
                FluentTheme.colors.onSurfaceVariant
            },
        )
    }
}

/** Copy for each failure kind: location problems have their own message. */
@StringRes
private fun PrayerErrorKind.descriptionRes(): Int = when (this) {
    PrayerErrorKind.LOCATION -> R.string.location_unavailable_body
    PrayerErrorKind.NETWORK, PrayerErrorKind.TIMEOUT -> R.string.prayer_error_network
    PrayerErrorKind.HTTP, PrayerErrorKind.MALFORMED, PrayerErrorKind.UNKNOWN -> R.string.prayer_error_body
}

