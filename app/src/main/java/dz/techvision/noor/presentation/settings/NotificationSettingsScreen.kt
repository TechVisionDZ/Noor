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
import androidx.compose.material.icons.rounded.Notifications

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
fun NotificationSettingsScreen(
    notificationsEnabled: Boolean,
    prayerRemindersEnabled: Boolean,
    fajrAdhanEnabled: Boolean,
    dhuhrAdhanEnabled: Boolean,
    asrAdhanEnabled: Boolean,
    maghribAdhanEnabled: Boolean,
    ishaAdhanEnabled: Boolean,
    onNotificationsEnabledChanged: (Boolean) -> Unit,
    onPrayerRemindersChanged: (Boolean) -> Unit,
    onFajrAdhanChanged: (Boolean) -> Unit,
    onDhuhrAdhanChanged: (Boolean) -> Unit,
    onAsrAdhanChanged: (Boolean) -> Unit,
    onMaghribAdhanChanged: (Boolean) -> Unit,
    onIshaAdhanChanged: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var permissionTrigger by remember { mutableStateOf(0) }

    val hasSystemPermission = remember(permissionTrigger) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PermissionChecker.PERMISSION_GRANTED
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        permissionTrigger++
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionTrigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val canScheduleExactAlarms = remember(permissionTrigger) {
        PrayerAlarmScheduler.canScheduleExactAlarms(context)
    }

    val areSystemNotificationsEnabled = remember(permissionTrigger) {
        androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    val openSystemNotificationSettings = {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    if (context !is android.app.Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(fallback)
            } catch (ignored: Exception) {}
        }
    }

    FluentScaffold(
        modifier = modifier,
        topBar = {
            FluentTopBar(
                title = { FluentText(stringResource(R.string.settings_notifications_menu_title)) },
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
            // Master notifications card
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
                        ) {
                            FluentIcon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = FluentTheme.colors.primary,
                            )
                            FluentText(
                                text = stringResource(R.string.notification_master_switch),
                                style = FluentTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FluentTheme.colors.onSurface,
                            )
                        }
                        FluentSwitch(
                            checked = notificationsEnabled,
                            onCheckedChange = onNotificationsEnabledChanged,
                        )
                    }

                    FluentText(
                        text = when {
                            !areSystemNotificationsEnabled -> stringResource(R.string.notification_system_status_blocked)
                            hasSystemPermission -> stringResource(R.string.notification_system_status_allowed)
                            else -> stringResource(R.string.notification_system_status_blocked)
                        },
                        style = FluentTheme.typography.bodyMedium,
                        color = if (areSystemNotificationsEnabled && hasSystemPermission) FluentTheme.colors.primary else FluentTheme.colors.error,
                    )

                    Spacer(Modifier.height(NoorDimens.Xs))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
                    ) {
                        if (!hasSystemPermission) {
                            FluentButton(
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                FluentText(stringResource(R.string.permission_action_request))
                            }
                        }
                        FluentOutlinedButton(
                            onClick = openSystemNotificationSettings,
                            modifier = Modifier.weight(1f),
                        ) {
                            FluentText(stringResource(R.string.notification_open_system_settings))
                        }
                    }
                }
            }

            if (notificationsEnabled) {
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
                        FluentText(
                            text = stringResource(R.string.notification_exact_alarm_title),
                            style = FluentTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FluentTheme.colors.onSurface,
                        )
                        FluentText(
                            text = if (canScheduleExactAlarms) {
                                stringResource(R.string.notification_exact_alarm_status_allowed)
                            } else {
                                stringResource(R.string.notification_exact_alarm_status_blocked)
                            },
                            style = FluentTheme.typography.bodyMedium,
                            color = if (canScheduleExactAlarms) {
                                FluentTheme.colors.primary
                            } else {
                                FluentTheme.colors.error
                            },
                        )
                        FluentText(
                            text = stringResource(R.string.notification_exact_alarm_summary),
                            style = FluentTheme.typography.bodySmall,
                            color = FluentTheme.colors.onSurfaceVariant,
                        )
                        if (!canScheduleExactAlarms) {
                            FluentButton(
                                onClick = {
                                    runCatching {
                                        val intent = PrayerAlarmScheduler.exactAlarmSettingsIntent(context).apply {
                                            if (context !is android.app.Activity) {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        }
                                        context.startActivity(intent)
                                    }.onFailure { openSystemNotificationSettings() }
                                },
                            ) {
                                FluentText(stringResource(R.string.notification_exact_alarm_grant))
                            }
                        }
                    }
                }
            }

            if (notificationsEnabled) {
                // General reminders toggle
                FluentCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = FluentCardDefaults.cardColors(
                        containerColor = FluentTheme.colors.surfaceVariant.copy(alpha = 0.5f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(NoorDimens.Md),
                        verticalArrangement = Arrangement.spacedBy(NoorDimens.Md),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FluentText(
                                text = stringResource(R.string.notification_prayer_reminders),
                                style = FluentTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = FluentTheme.colors.onSurface,
                            )
                            FluentSwitch(
                                checked = prayerRemindersEnabled,
                                onCheckedChange = onPrayerRemindersChanged,
                            )
                        }
                    }
                }

                if (prayerRemindersEnabled) {
                    // Per-prayer Adhan settings card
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
                            FluentText(
                                text = "Adhan by Prayer",
                                style = FluentTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FluentTheme.colors.primary,
                            )
                            FluentText(
                                text = "Enable or disable Adhan and sound for each individual prayer",
                                style = FluentTheme.typography.bodySmall,
                                color = FluentTheme.colors.onSurfaceVariant,
                            )

                            Spacer(Modifier.height(NoorDimens.Xs))

                            PrayerAdhanRow("Fajr (الفجر)", fajrAdhanEnabled, onFajrAdhanChanged)
                            PrayerAdhanRow("Dhuhr (الظهر)", dhuhrAdhanEnabled, onDhuhrAdhanChanged)
                            PrayerAdhanRow("Asr (العصر)", asrAsrEnabled(asrAdhanEnabled), onAsrAdhanChanged)
                            PrayerAdhanRow("Maghrib (المغرب)", maghribAdhanEnabled, onMaghribAdhanChanged)
                            PrayerAdhanRow("Isha (العشاء)", ishaAdhanEnabled, onIshaAdhanChanged)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun asrAsrEnabled(enabled: Boolean) = enabled

@Composable
private fun PrayerAdhanRow(title: String, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FluentText(
            text = title,
            style = FluentTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = FluentTheme.colors.onSurface,
        )
        FluentSwitch(
            checked = enabled,
            onCheckedChange = onCheckedChange,
        )
    }
}
