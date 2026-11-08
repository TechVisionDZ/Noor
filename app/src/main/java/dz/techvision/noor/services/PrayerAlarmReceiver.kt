package dz.techvision.noor.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dz.techvision.noor.domain.model.PrayerName
import dz.techvision.noor.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** The subset of user settings that decides whether an alarm produces a reminder. */
internal data class PrayerReminderPreferences(
    val notificationsEnabled: Boolean,
    val prayerRemindersEnabled: Boolean,
    val adhanEnabled: Map<PrayerName, Boolean>,
) {
    fun isAdhanEnabled(prayer: PrayerName): Boolean = adhanEnabled[prayer] ?: true
}

internal suspend fun SettingsRepository.readReminderPreferences(): PrayerReminderPreferences =
    PrayerReminderPreferences(
        notificationsEnabled = notificationsEnabled.first(),
        prayerRemindersEnabled = prayerRemindersEnabled.first(),
        adhanEnabled = mapOf(
            PrayerName.FAJR to fajrAdhanEnabled.first(),
            PrayerName.DHUHR to dhuhrAdhanEnabled.first(),
            PrayerName.ASR to asrAdhanEnabled.first(),
            PrayerName.MAGHRIB to maghribAdhanEnabled.first(),
            PrayerName.ISHA to ishaAdhanEnabled.first(),
        ),
    )

/**
 * Entry point of the prayer alarm.
 *
 * Ordering is deliberate: the reminder notification is posted first, then the
 * Adhan foreground service is started. If Android refuses the background
 * service start (for example because the user denied "Alarms & reminders"),
 * the prayer reminder is still visible. Audio failures never hide the reminder.
 */
class PrayerAlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "PrayerAlarmReceiver"
        const val ACTION_PRAYER_ALARM = "dz.techvision.noor.ACTION_PRAYER_ALARM"
    }

    /**
     * Settings source, replaceable in tests. The default reads the persistent
     * DataStore exactly as production does.
     */
    internal var preferencesLoader: suspend (Context) -> PrayerReminderPreferences = { context ->
        ServiceLocator.init(context)
        ServiceLocator.settingsRepository.readReminderPreferences()
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "onReceive triggered with action: ${intent.action}")
        if (intent.action != ACTION_PRAYER_ALARM) return

        val appContext = context.applicationContext
        val prayerNameStr = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: return
        val prayerName = runCatching { PrayerName.valueOf(prayerNameStr) }.getOrNull()
        if (prayerName == null) {
            Log.e(TAG, "Unknown prayer name extra: $prayerNameStr")
            return
        }

        val preferences = runCatching { runBlocking { preferencesLoader(appContext) } }
            .getOrElse { e ->
                Log.e(TAG, "Unable to read prayer notification preferences", e)
                return
            }

        if (!preferences.notificationsEnabled || !preferences.prayerRemindersEnabled) {
            Log.d(TAG, "Notifications or prayer reminders disabled, ignoring alarm broadcast")
            return
        }

        if (!preferences.isAdhanEnabled(prayerName)) {
            Log.d(TAG, "Adhan for $prayerName is disabled by user setting, skipping reminder")
            return
        }

        NotificationChannels.createChannels(appContext)
        PrayerNotifications.showPrayerTime(appContext, prayerName)
        AdhanPlaybackService.start(appContext, prayerName)
    }
}
