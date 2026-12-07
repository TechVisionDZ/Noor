package dz.techvision.noor.presentation.settings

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import dz.techvision.noor.ui.design.NoorInsetDivider
import dz.techvision.noor.ui.design.NoorPrimaryButton
import dz.techvision.noor.ui.design.NoorSecondaryButton
import dz.techvision.noor.ui.design.NoorSectionHeader
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorSwitch
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.NoorTopBar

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
    val colors = NoorDesign.colors
    var permissionTrigger by remember { mutableStateOf(0) }

    val hasSystemPermission = remember(permissionTrigger) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PermissionChecker.PERMISSION_GRANTED
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { permissionTrigger++ }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permissionTrigger++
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
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            } catch (_: Exception) {
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        NoorAuroraBackground()
        Column(Modifier.fillMaxSize()) {
            NoorTopBar(
                title = stringResource(R.string.settings_notifications_menu_title),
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
                // Master switch -------------------------------------------------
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
                            NoorText(
                                text = stringResource(R.string.notification_master_switch),
                                style = NoorDesign.type.headline,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            NoorSwitch(
                                checked = notificationsEnabled,
                                onCheckedChange = onNotificationsEnabledChanged,
                            )
                        }

                        val systemOk = areSystemNotificationsEnabled && hasSystemPermission
                        NoorText(
                            text = stringResource(
                                if (systemOk) {
                                    R.string.notification_system_status_allowed
                                } else {
                                    R.string.notification_system_status_blocked
                                },
                            ),
                            style = NoorDesign.type.subheadline,
                            color = if (systemOk) colors.primary else colors.danger,
                        )

                        Spacer(Modifier.size(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                        ) {
                            if (!hasSystemPermission) {
                                Box(Modifier.weight(1f)) {
                                    NoorPrimaryButton(
                                        text = stringResource(R.string.permission_action_request),
                                        onClick = {
                                            permissionLauncher.launch(
                                                Manifest.permission.POST_NOTIFICATIONS,
                                            )
                                        },
                                    )
                                }
                            }
                            Box(Modifier.weight(1f)) {
                                NoorSecondaryButton(
                                    text = stringResource(R.string.notification_open_system_settings),
                                    onClick = openSystemNotificationSettings,
                                )
                            }
                        }
                    }
                }

                if (notificationsEnabled) {
                    // Exact alarms --------------------------------------------
                    NoorSectionHeader(title = stringResource(R.string.notification_exact_alarm_title))
                    GlassPane(modifier = Modifier.fillMaxWidth(), elevated = false) {
                        Column(
                            Modifier.padding(NoorSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            NoorText(
                                text = stringResource(
                                    if (canScheduleExactAlarms) {
                                        R.string.notification_exact_alarm_status_allowed
                                    } else {
                                        R.string.notification_exact_alarm_status_blocked
                                    },
                                ),
                                style = NoorDesign.type.footnote,
                                color = if (canScheduleExactAlarms) colors.primary else colors.danger,
                            )
                            NoorText(
                                text = stringResource(R.string.notification_exact_alarm_summary),
                                style = NoorDesign.type.subheadline,
                                color = colors.textSecondary,
                            )
                            if (!canScheduleExactAlarms) {
                                Spacer(Modifier.size(4.dp))
                                NoorSecondaryButton(
                                    text = stringResource(R.string.notification_exact_alarm_grant),
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                PrayerAlarmScheduler.exactAlarmSettingsIntent(context)
                                                    .apply {
                                                        if (context !is android.app.Activity) {
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                    },
                                            )
                                        }.onFailure { openSystemNotificationSettings() }
                                    },
                                )
                            }
                        }
                    }

                    // Reminders ----------------------------------------------
                    GlassPane(modifier = Modifier.fillMaxWidth(), elevated = false) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(NoorSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            NoorText(
                                text = stringResource(R.string.notification_prayer_reminders),
                                style = NoorDesign.type.body,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            NoorSwitch(
                                checked = prayerRemindersEnabled,
                                onCheckedChange = onPrayerRemindersChanged,
                            )
                        }
                    }

                    if (prayerRemindersEnabled) {
                        NoorSectionHeader(
                            title = stringResource(R.string.notification_adhan_by_prayer),
                        )
                        GlassPane(modifier = Modifier.fillMaxWidth(), elevated = false) {
                            Column(Modifier.padding(vertical = 4.dp)) {
                                AdhanRow(
                                    title = stringResource(R.string.prayer_fajr),
                                    checked = fajrAdhanEnabled,
                                    onCheckedChange = onFajrAdhanChanged,
                                )
                                NoorInsetDivider(startIndent = 16.dp)
                                AdhanRow(
                                    title = stringResource(R.string.prayer_dhuhr),
                                    checked = dhuhrAdhanEnabled,
                                    onCheckedChange = onDhuhrAdhanChanged,
                                )
                                NoorInsetDivider(startIndent = 16.dp)
                                AdhanRow(
                                    title = stringResource(R.string.prayer_asr),
                                    checked = asrAdhanEnabled,
                                    onCheckedChange = onAsrAdhanChanged,
                                )
                                NoorInsetDivider(startIndent = 16.dp)
                                AdhanRow(
                                    title = stringResource(R.string.prayer_maghrib),
                                    checked = maghribAdhanEnabled,
                                    onCheckedChange = onMaghribAdhanChanged,
                                )
                                NoorInsetDivider(startIndent = 16.dp)
                                AdhanRow(
                                    title = stringResource(R.string.prayer_isha),
                                    checked = ishaAdhanEnabled,
                                    onCheckedChange = onIshaAdhanChanged,
                                )
                            }
                        }
                        NoorText(
                            text = stringResource(R.string.notification_adhan_by_prayer_hint),
                            style = NoorDesign.type.caption,
                            color = colors.textTertiary,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdhanRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        NoorText(
            text = title,
            style = NoorDesign.type.body,
            color = NoorDesign.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        NoorSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
