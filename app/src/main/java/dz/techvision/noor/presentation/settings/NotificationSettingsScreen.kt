package dz.techvision.noor.presentation.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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

@OptIn(ExperimentalMaterial3Api::class)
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
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PermissionChecker.PERMISSION_GRANTED
        } else {
            true
        }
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
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            PrayerAlarmScheduler.canScheduleExactAlarms(context)
    }

    val openSystemNotificationSettings = {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(fallback)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_notifications_menu_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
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
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.notification_master_switch),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = onNotificationsEnabledChanged,
                        )
                    }

                    Text(
                        text = if (hasSystemPermission) {
                            stringResource(R.string.notification_system_status_allowed)
                        } else {
                            stringResource(R.string.notification_system_status_blocked)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasSystemPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )

                    Spacer(Modifier.height(NoorDimens.Xs))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
                    ) {
                        if (!hasSystemPermission && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.permission_action_request))
                            }
                        }
                        OutlinedButton(
                            onClick = openSystemNotificationSettings,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.notification_open_system_settings))
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && notificationsEnabled) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(NoorDimens.Md),
                        verticalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
                    ) {
                        Text(
                            text = stringResource(R.string.notification_exact_alarm_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (canScheduleExactAlarms) {
                                stringResource(R.string.notification_exact_alarm_status_allowed)
                            } else {
                                stringResource(R.string.notification_exact_alarm_status_blocked)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (canScheduleExactAlarms) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        )
                        Text(
                            text = stringResource(R.string.notification_exact_alarm_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!canScheduleExactAlarms) {
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            PrayerAlarmScheduler.exactAlarmSettingsIntent(context),
                                        )
                                    }.onFailure { openSystemNotificationSettings() }
                                },
                            ) {
                                Text(stringResource(R.string.notification_exact_alarm_grant))
                            }
                        }
                    }
                }
            }

            if (notificationsEnabled) {
                // General reminders toggle
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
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
                            Text(
                                text = stringResource(R.string.notification_prayer_reminders),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Switch(
                                checked = prayerRemindersEnabled,
                                onCheckedChange = onPrayerRemindersChanged,
                            )
                        }
                    }
                }

                if (prayerRemindersEnabled) {
                    // Per-prayer Adhan settings card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(NoorDimens.Md),
                            verticalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
                        ) {
                            Text(
                                text = "Adhan by Prayer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Enable or disable Adhan and sound for each individual prayer",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(
            checked = enabled,
            onCheckedChange = onCheckedChange,
        )
    }
}
