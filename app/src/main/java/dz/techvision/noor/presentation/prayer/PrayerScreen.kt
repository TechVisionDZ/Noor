package dz.techvision.noor.presentation.prayer

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.HeroPane
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorPrimaryButton
import dz.techvision.noor.ui.design.NoorScreen
import dz.techvision.noor.ui.design.NoorSecondaryButton
import dz.techvision.noor.ui.design.NoorSpinner
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.presentation.common.LocationPermissionCardUi
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.sin

/**
 * Prayer Times destination.
 *
 * The presentation is built around a single idea: the day is a circle. An arc
 * carries every prayer from Fajr to Isha, the current position is lit, and the
 * next prayer sits at its centre with the live countdown. Below it, the full
 * day reads as a calm schedule rather than a table.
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
    NoorScreen(
        modifier = modifier.testTag("prayer_screen"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.lg),
    ) {
        PrayerHeader(state)

        if (state.permission == LocationPermissionUiState.GRANTED ||
            state.locationMode == LocationMode.MANUAL
        ) {
            when (val schedule = state.schedule) {
                PrayerScheduleUi.Idle -> Unit

                is PrayerScheduleUi.Failed -> {
                    FailedState(kind = schedule.kind, onRetry = onRetry)
                }

                is PrayerScheduleUi.Loading -> {
                    if (schedule.cached == null) {
                        LoadingPane()
                    } else {
                        ScheduleBlock(schedule.cached, next, fromCache = true)
                    }
                }

                is PrayerScheduleUi.Ready ->
                    ScheduleBlock(schedule.today, next, fromCache = schedule.fromCache)
            }

            LocationLine(state)
        } else {
            GlassPane(modifier = Modifier.fillMaxWidth()) {
                LocationPermissionCardUi(
                    permission = state.permission,
                    body = stringResource(R.string.location_permission_body_prayer),
                    onGrant = onGrant,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.padding(NoorSpacing.lg),
                )
            }
        }
    }
}

/** Eyebrow date, display title and the Hijri line in gold. */
@Composable
private fun PrayerHeader(state: PrayerUiState) {
    val colors = NoorDesign.colors
    val schedule = when (val s = state.schedule) {
        is PrayerScheduleUi.Ready -> s.today
        is PrayerScheduleUi.Loading -> s.cached
        else -> null
    }
    val displayDate = schedule?.date ?: LocalDate.now()

    Column(Modifier.fillMaxWidth()) {
        NoorText(
            text = NoorFormatters.date(displayDate),
            style = NoorDesign.type.caption,
            color = colors.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.size(6.dp))
        NoorText(
            text = stringResource(R.string.prayer_title),
            style = NoorDesign.type.largeTitle,
            color = colors.textPrimary,
        )
        schedule?.hijriReadable?.let { hijri ->
            Spacer(Modifier.size(2.dp))
            NoorText(
                text = hijri,
                style = NoorDesign.type.subheadline,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ScheduleBlock(
    today: DailyPrayerSchedule,
    next: NextPrayerUi,
    fromCache: Boolean,
) {
    val nextReady = next as? NextPrayerUi.Ready

    NextPrayerHero(schedule = today, next = nextReady)

    if (fromCache) {
        OfflinePill()
    }

    PrayerScheduleCard(schedule = today, next = nextReady)

    NoorText(
        text = stringResource(R.string.prayer_source),
        style = NoorDesign.type.caption,
        color = NoorDesign.colors.textTertiary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

/**
 * The hero: an arc of the day with the next prayer at its centre.
 */
@Composable
private fun NextPrayerHero(
    schedule: DailyPrayerSchedule,
    next: NextPrayerUi.Ready?,
) {
    val colors = NoorDesign.colors
    HeroPane(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_next_card"),
    ) {
        Column(Modifier.padding(NoorSpacing.lg)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NoorText(
                    text = stringResource(R.string.prayer_next_title),
                    style = NoorDesign.type.caption,
                    color = colors.heroAccent,
                    modifier = Modifier.weight(1f),
                )
                if (next != null) {
                    Row(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.12f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        NoorIcon(
                            NoorIcons.Clock,
                            null,
                            tint = colors.heroAccent,
                            size = 12.dp,
                        )
                        NoorText(
                            text = NoorFormatters.prayerTime(next.time),
                            style = NoorDesign.type.caption,
                            color = colors.onHero,
                        )
                    }
                }
            }

            Spacer(Modifier.size(NoorSpacing.sm))

            PrayerArc(
                schedule = schedule,
                nextPrayer = next?.prayer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (next != null) {
                        NoorText(
                            text = stringResource(next.prayer.labelRes),
                            style = NoorDesign.type.title1,
                            color = colors.onHero,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.size(2.dp))
                        NoorText(
                            text = NoorFormatters.countdown(next.remaining),
                            style = NoorDesign.type.numeric.copy(
                                fontSize = NoorDesign.type.numeric.fontSize * 0.86f,
                            ),
                            color = colors.onHero,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("prayer_countdown"),
                        )
                        NoorText(
                            text = NoorFormatters.prayerTime(next.time),
                            style = NoorDesign.type.footnote,
                            color = colors.heroAccent,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        NoorText(
                            text = stringResource(R.string.prayer_loading),
                            style = NoorDesign.type.body,
                            color = colors.onHero,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The day arc.
 *
 * Angles are derived from the actual prayer times, so the lit position on the
 * arc always matches the real time of day; the next prayer is marked with a
 * gold halo.
 */
@Composable
private fun PrayerArc(
    schedule: DailyPrayerSchedule,
    nextPrayer: PrayerName?,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit,
) {
    val colors = NoorDesign.colors
    val prayers = PrayerName.obligatoryPrayers
    val times = prayers.associateWith { name ->
        schedule.prayers.firstOrNull { it.prayer == name }?.time
    }
    val first = times[PrayerName.FAJR]
    val last = times[PrayerName.ISHA]

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2f + 8.dp.toPx()
            val arcSize = Size(size.width - inset * 2, (size.height - inset * 2) * 1.62f)
            val topLeft = Offset(inset, inset + (size.height - inset * 2 - arcSize.height) / 2f)
            val startAngle = 150f
            val sweep = 240f

            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            if (first == null || last == null) return@Canvas

            fun fractionAt(time: LocalTime): Float {
                val start = first.toSecondOfDay().toFloat()
                val end = last.toSecondOfDay().toFloat()
                val span = (end - start).takeIf { it > 0f } ?: 1f
                return ((time.toSecondOfDay().toFloat() - start) / span).coerceIn(0f, 1f)
            }

            val now = LocalTime.now()
            val nowFraction = fractionAt(now)
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        colors.heroAccent.copy(alpha = 0.9f),
                        colors.primary.copy(alpha = 0.9f),
                        colors.heroAccent.copy(alpha = 0.9f),
                    ),
                ),
                startAngle = startAngle,
                sweepAngle = sweep * nowFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            fun point(fraction: Float, radiusFactor: Float): Offset {
                val angle = Math.toRadians((startAngle + sweep * fraction).toDouble())
                val centerX = topLeft.x + arcSize.width / 2f
                val centerY = topLeft.y + arcSize.height / 2f
                return Offset(
                    centerX + (sin(angle) * arcSize.width / 2f * radiusFactor).toFloat(),
                    centerY - (cos(angle) * arcSize.height / 2f * radiusFactor).toFloat(),
                )
            }

            prayers.forEach { name ->
                val time = times[name] ?: return@forEach
                val p = point(fractionAt(time), 1f)
                val isNext = name == nextPrayer
                if (isNext) {
                    drawCircle(colors.heroAccent.copy(alpha = 0.25f), 13.dp.toPx(), p)
                }
                drawCircle(
                    color = if (isNext) colors.heroAccent else Color.White.copy(alpha = 0.55f),
                    radius = if (isNext) 6.dp.toPx() else 4.dp.toPx(),
                    center = p,
                )
            }

            // Current position: a warm bead riding on the arc.
            val bead = point(nowFraction, 1f)
            drawCircle(Color.White, 5.5.dp.toPx(), bead)
            drawCircle(
                colors.heroAccent,
                5.5.dp.toPx(),
                bead,
                style = Stroke(width = 1.6.dp.toPx()),
            )
        }

        Box(
            Modifier
                .padding(top = 6.dp)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            centerContent()
        }
    }
}

@Composable
private fun PrayerScheduleCard(
    schedule: DailyPrayerSchedule,
    next: NextPrayerUi.Ready?,
) {
    GlassPane(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_list"),
    ) {
        Column(Modifier.padding(vertical = 6.dp)) {
            PrayerName.obligatoryPrayers.forEachIndexed { index, name ->
                val time = schedule.prayers.firstOrNull { it.prayer == name }?.time
                val isNext = next != null && next.prayer == name && next.date == schedule.date
                PrayerRow(
                    name = name,
                    time = time?.let { NoorFormatters.prayerTime(it) } ?: "--:--",
                    isNext = isNext,
                )
                if (index < PrayerName.obligatoryPrayers.lastIndex) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 58.dp, end = 18.dp)
                            .height(0.8.dp)
                            .background(NoorDesign.colors.separator),
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerRow(name: PrayerName, time: String, isNext: Boolean) {
    val colors = NoorDesign.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .background(
                if (isNext) colors.primarySoft else Color.Transparent,
                RoundedCornerShape(16.dp),
            )
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("prayer_row_${name.apiKey}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(30.dp)
                .background(
                    if (isNext) colors.primary else colors.glassTint,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            NoorIcon(
                icon = iconFor(name),
                contentDescription = null,
                tint = if (isNext) colors.onPrimary else colors.textSecondary,
                size = 15.dp,
            )
        }
        NoorText(
            text = stringResource(name.labelRes),
            style = NoorDesign.type.headline,
            color = if (isNext) colors.onPrimarySoft else colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (isNext) {
            NoorText(
                text = stringResource(R.string.prayer_next_pill),
                style = NoorDesign.type.caption,
                color = colors.onPrimarySoft.copy(alpha = 0.8f),
            )
            Spacer(Modifier.size(6.dp))
        }
        NoorText(
            text = time,
            style = NoorDesign.type.callout,
            color = if (isNext) colors.onPrimarySoft else colors.textSecondary,
        )
    }
}

private fun iconFor(name: PrayerName) = when (name) {
    PrayerName.FAJR -> NoorIcons.Moon
    PrayerName.SUNRISE -> NoorIcons.Sunrise
    PrayerName.DHUHR -> NoorIcons.Sun
    PrayerName.ASR -> NoorIcons.Sun
    PrayerName.SUNSET -> NoorIcons.Sunset
    PrayerName.MAGHRIB -> NoorIcons.Sunset
    PrayerName.ISHA -> NoorIcons.Star
}

@Composable
private fun LocationLine(state: PrayerUiState) {
    val label = when {
        state.isLocating -> stringResource(R.string.prayer_detecting_location)
        !state.locationLabel.isNullOrBlank() -> state.locationLabel!!
        else -> stringResource(R.string.location_city_unknown)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        NoorIcon(
            NoorIcons.Location,
            null,
            tint = NoorDesign.colors.textTertiary,
            size = 13.dp,
        )
        NoorText(
            text = label,
            style = NoorDesign.type.caption,
            color = NoorDesign.colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OfflinePill() {
    val colors = NoorDesign.colors
    Row(
        modifier = Modifier
            .background(colors.glassTint, CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag("prayer_offline_badge"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        NoorIcon(
            NoorIcons.CloudOff,
            null,
            tint = colors.textSecondary,
            size = 14.dp,
        )
        NoorText(
            text = stringResource(R.string.prayer_offline_badge),
            style = NoorDesign.type.caption,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun LoadingPane() {
    GlassPane(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_loading"),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(NoorSpacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NoorSpinner(size = 28.dp)
            Spacer(Modifier.size(NoorSpacing.md))
            NoorText(
                text = stringResource(R.string.prayer_loading),
                style = NoorDesign.type.subheadline,
                color = NoorDesign.colors.textSecondary,
            )
        }
    }
}

@Composable
private fun FailedState(kind: PrayerErrorKind, onRetry: () -> Unit) {
    GlassPane(modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(NoorSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
        ) {
            NoorIcon(
                NoorIcons.Alert,
                null,
                tint = NoorDesign.colors.accent,
                size = 26.dp,
            )
            NoorText(
                text = stringResource(R.string.prayer_error_title),
                style = NoorDesign.type.title3,
                textAlign = TextAlign.Center,
            )
            NoorText(
                text = stringResource(kind.descriptionRes()),
                style = NoorDesign.type.subheadline,
                color = NoorDesign.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.size(NoorSpacing.xs))
            NoorSecondaryButton(
                text = stringResource(R.string.action_retry),
                onClick = onRetry,
            )
        }
    }
}

@StringRes
private fun PrayerErrorKind.descriptionRes(): Int = when (this) {
    PrayerErrorKind.LOCATION -> R.string.location_unavailable_body
    PrayerErrorKind.NETWORK, PrayerErrorKind.TIMEOUT -> R.string.prayer_error_network
    PrayerErrorKind.HTTP, PrayerErrorKind.MALFORMED, PrayerErrorKind.UNKNOWN -> R.string.prayer_error_body
}
