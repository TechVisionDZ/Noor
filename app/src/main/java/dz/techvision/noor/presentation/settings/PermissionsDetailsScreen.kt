package dz.techvision.noor.presentation.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning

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
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dz.techvision.noor.R
import dz.techvision.noor.services.PrayerAlarmScheduler
import dz.techvision.noor.ui.theme.NoorDimens
import dz.techvision.noor.ui.fluent.*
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
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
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
    ) {
        permissionStateTrigger++
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        permissionStateTrigger++
    }

    val openAppSettings = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        context.startActivity(intent)
    }

    FluentScaffold(
        modifier = modifier,
        topBar = {
            FluentTopBar(
                title = { FluentText(stringResource(R.string.settings_permissions_menu_title)) },
                navigationIcon = {
                    FluentIconButton(onClick = onBack) {
                        FluentIcon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(NoorDimens.Md),
            verticalArrangement = Arrangement.spacedBy(NoorDimens.Md),
        ) {
            PermissionCard(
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

            PermissionCard(
                title = stringResource(R.string.perm_notifications_title),
                description = stringResource(R.string.perm_notifications_desc),
                isGranted = hasNotification,
                onRequest = {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
                onOpenSettings = openAppSettings,
            )

            PermissionCard(
                title = stringResource(R.string.notification_exact_alarm_title),
                description = stringResource(R.string.notification_exact_alarm_summary),
                isGranted = hasExactAlarms,
                onRequest = {
                    runCatching {
                        context.startActivity(PrayerAlarmScheduler.exactAlarmSettingsIntent(context))
                    }.onFailure { openAppSettings() }
                },
                onOpenSettings = openAppSettings,
            )
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    isGranted: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    showActions: Boolean = true,
) {
    FluentCard(
        modifier = Modifier.fillMaxWidth(),
        colors = FluentCardDefaults.cardColors(
            containerColor = FluentTheme.colors.surfaceVariant.copy(alpha = 0.5f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(NoorDimens.Md),
            verticalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FluentText(
                    text = title,
                    style = FluentTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FluentTheme.colors.onSurface,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FluentIcon(
                        imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (isGranted) FluentTheme.colors.primary else FluentTheme.colors.error,
                        modifier = Modifier.padding(end = NoorDimens.Xs),
                    )
                    FluentText(
                        text = if (isGranted) stringResource(R.string.permission_status_granted) else stringResource(R.string.permission_status_denied),
                        style = FluentTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (isGranted) FluentTheme.colors.primary else FluentTheme.colors.error,
                    )
                }
            }

            FluentText(
                text = description,
                style = FluentTheme.typography.bodyMedium,
                color = FluentTheme.colors.onSurfaceVariant,
            )

            if (showActions) {
                Spacer(Modifier.height(NoorDimens.Xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
                ) {
                    if (!isGranted) {
                        FluentButton(
                            onClick = onRequest,
                            modifier = Modifier.weight(1f),
                        ) {
                            FluentText(stringResource(R.string.permission_action_request))
                        }
                    }
                    FluentOutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                    ) {
                        FluentText(stringResource(R.string.permission_action_settings))
                    }
                }
            }
        }
    }
}
