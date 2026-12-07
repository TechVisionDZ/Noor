package dz.techvision.noor.presentation.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dz.techvision.noor.R
import dz.techvision.noor.services.PrayerAlarmScheduler
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorAuroraBackground
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorPrimaryButton
import dz.techvision.noor.ui.design.NoorSecondaryButton
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.NoorTopBar

@Composable
fun PermissionsDetailsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var permissionStateTrigger by remember { mutableStateOf(0) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionStateTrigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasLocation = remember(permissionStateTrigger) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PermissionChecker.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PermissionChecker.PERMISSION_GRANTED
    }

    val hasNotification = remember(permissionStateTrigger) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PermissionChecker.PERMISSION_GRANTED
    }

    val hasExactAlarms = remember(permissionStateTrigger) {
        PrayerAlarmScheduler.canScheduleExactAlarms(context)
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissionStateTrigger++ }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { permissionStateTrigger++ }

    val openAppSettings = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        context.startActivity(intent)
    }

    Box(modifier.fillMaxSize()) {
        NoorAuroraBackground()
        Column(Modifier.fillMaxSize()) {
            NoorTopBar(
                title = stringResource(R.string.settings_permissions_menu_title),
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NoorSpacing.screenPadding)
                    .padding(bottom = NoorSpacing.xxl),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
            ) {
                PermissionPane(
                    title = stringResource(R.string.perm_location_title),
                    description = stringResource(R.string.perm_location_desc),
                    isGranted = hasLocation,
                    onRequest = {
                        locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    },
                    onOpenSettings = openAppSettings,
                )
                PermissionPane(
                    title = stringResource(R.string.perm_notifications_title),
                    description = stringResource(R.string.perm_notifications_desc),
                    isGranted = hasNotification,
                    onRequest = {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    onOpenSettings = openAppSettings,
                )
                PermissionPane(
                    title = stringResource(R.string.notification_exact_alarm_title),
                    description = stringResource(R.string.notification_exact_alarm_summary),
                    isGranted = hasExactAlarms,
                    onRequest = {
                        runCatching {
                            context.startActivity(
                                PrayerAlarmScheduler.exactAlarmSettingsIntent(context),
                            )
                        }.onFailure { openAppSettings() }
                    },
                    onOpenSettings = openAppSettings,
                )
            }
        }
    }
}

@Composable
private fun PermissionPane(
    title: String,
    description: String,
    isGranted: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    showActions: Boolean = true,
) {
    val colors = NoorDesign.colors
    GlassPane(modifier = Modifier.fillMaxWidth(), elevated = false) {
        Column(
            Modifier.padding(NoorSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .background(
                            if (isGranted) colors.primarySoft else colors.accentSoft,
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    NoorIcon(
                        icon = if (isGranted) NoorIcons.Check else NoorIcons.Alert,
                        contentDescription = null,
                        tint = if (isGranted) colors.onPrimarySoft else colors.onAccentSoft,
                        size = 16.dp,
                    )
                }
                NoorText(
                    text = title,
                    style = NoorDesign.type.headline,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                NoorText(
                    text = stringResource(
                        if (isGranted) {
                            R.string.permission_status_granted
                        } else {
                            R.string.permission_status_denied
                        },
                    ),
                    style = NoorDesign.type.caption,
                    color = if (isGranted) colors.primary else colors.danger,
                )
            }

            NoorText(
                text = description,
                style = NoorDesign.type.subheadline,
                color = colors.textSecondary,
            )

            if (showActions) {
                Spacer(Modifier.size(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                ) {
                    if (!isGranted) {
                        Box(Modifier.weight(1f)) {
                            NoorPrimaryButton(
                                text = stringResource(R.string.permission_action_request),
                                onClick = onRequest,
                            )
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        NoorSecondaryButton(
                            text = stringResource(R.string.permission_action_settings),
                            onClick = onOpenSettings,
                        )
                    }
                }
            }
        }
    }
}
