package dz.techvision.noor.presentation.qibla

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dz.techvision.noor.R
import dz.techvision.noor.data.local.location.AndroidLocationPermissionChecker
import dz.techvision.noor.presentation.common.LocationPermissionCardUi
import dz.techvision.noor.presentation.common.LocationPermissionUiState
import dz.techvision.noor.services.ServiceLocator
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.HeroPane
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorEmptyState
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorPrimaryButton
import dz.techvision.noor.ui.design.NoorScreen
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorSpinner
import dz.techvision.noor.ui.design.NoorStatPill
import dz.techvision.noor.ui.design.NoorText
import kotlin.math.abs
import kotlin.math.min

/**
 * Qibla destination.
 *
 * The dial lives on the emerald hero, which gives the gold needle the single
 * highest contrast on the screen. The lifecycle wiring of the sensor is
 * unchanged: it runs only between ON_START and ON_STOP, so leaving the tab or
 * backgrounding the app stops it without a second registration.
 */
@Composable
fun QiblaScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val viewModel = viewModel {
        QiblaViewModel(
            permissionChecker = AndroidLocationPermissionChecker(context),
            locationRepository = ServiceLocator.locationRepository,
            headingSensor = ServiceLocator.headingSensor(context),
        )
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onScreenActive() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onScreenInactive() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenEntered() }

    QiblaScreenContent(
        state = state,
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
private fun QiblaScreenContent(
    state: QiblaUiState,
    onGrant: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorDesign.colors

    NoorScreen(
        modifier = modifier.testTag("qibla_screen"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.lg),
    ) {
        Column(Modifier.fillMaxWidth()) {
            NoorText(
                text = stringResource(R.string.qibla_title),
                style = NoorDesign.type.largeTitle,
                color = colors.textPrimary,
            )
            NoorText(
                text = stringResource(R.string.qibla_subtitle),
                style = NoorDesign.type.subheadline,
                color = colors.textSecondary,
            )
        }

        when {
            !state.sensorAvailable -> GlassPane(modifier = Modifier.fillMaxWidth()) {
                NoorEmptyState(
                    icon = NoorIcons.Compass,
                    title = stringResource(R.string.qibla_sensor_unavailable),
                    description = stringResource(R.string.qibla_sensor_unavailable_body),
                    modifier = Modifier.padding(NoorSpacing.lg),
                )
            }

            state.permission != LocationPermissionUiState.GRANTED -> GlassPane(
                modifier = Modifier.fillMaxWidth(),
            ) {
                LocationPermissionCardUi(
                    permission = state.permission,
                    body = stringResource(R.string.location_permission_body_qibla),
                    onGrant = onGrant,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.padding(NoorSpacing.lg),
                )
            }

            !state.locationReady -> {
                if (state.isLocating) {
                    GlassPane(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(NoorSpacing.xxl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
                        ) {
                            NoorSpinner(size = 28.dp)
                            NoorText(
                                text = stringResource(R.string.location_detecting),
                                style = NoorDesign.type.subheadline,
                                color = colors.textSecondary,
                            )
                        }
                    }
                } else {
                    GlassPane(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(NoorSpacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                        ) {
                            NoorText(
                                text = stringResource(R.string.location_unavailable_title),
                                style = NoorDesign.type.title3,
                                textAlign = TextAlign.Center,
                            )
                            NoorText(
                                text = stringResource(R.string.location_unavailable_body),
                                style = NoorDesign.type.subheadline,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                            NoorPrimaryButton(
                                text = stringResource(R.string.action_retry),
                                onClick = onRetry,
                                modifier = Modifier.padding(top = NoorSpacing.sm),
                            )
                        }
                    }
                }
            }

            else -> {
                val bearing = state.bearingToKaaba ?: 0f
                val aligned = abs(normaliseDelta(state.headingDegrees - bearing)) <= 6f

                HeroPane(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qibla_compass"),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(NoorSpacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        NoorQiblaCompass(
                            headingDegrees = state.headingDegrees,
                            bearingToKaaba = bearing,
                            aligned = aligned,
                            modifier = Modifier.size(300.dp),
                        )

                        Spacer(Modifier.size(NoorSpacing.xs))

                        if (aligned) {
                            NoorText(
                                text = stringResource(R.string.qibla_aligned),
                                style = NoorDesign.type.headline,
                                color = colors.heroAccent,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.size(6.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                        ) {
                            Box(Modifier.weight(1f)) {
                                NoorStatPill(
                                    icon = NoorIcons.Compass,
                                    label = "",
                                    value = stringResource(
                                        R.string.qibla_heading_fmt,
                                        state.headingDegrees.toInt(),
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                NoorStatPill(
                                    icon = NoorIcons.Kaaba,
                                    label = "",
                                    value = stringResource(
                                        R.string.qibla_kaaba_bearing_fmt,
                                        bearing.toInt(),
                                    ),
                                    highlight = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        if (state.accuracyLow) {
                            Spacer(Modifier.size(NoorSpacing.sm))
                            NoorText(
                                text = stringResource(R.string.qibla_calibrate_hint),
                                style = NoorDesign.type.caption,
                                color = colors.onHero.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Smallest signed difference between two compass angles. */
private fun normaliseDelta(delta: Float): Float {
    var d = delta % 360f
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return d
}
