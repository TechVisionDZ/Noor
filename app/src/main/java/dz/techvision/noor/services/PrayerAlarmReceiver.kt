package dz.techvision.noor.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dz.techvision.noor.domain.model.PrayerName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class PrayerAlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "PrayerAlarmReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "onReceive triggered with action: ${intent.action}")
        if (intent.action != "dz.techvision.noor.ACTION_PRAYER_ALARM") return

        runCatching { ServiceLocator.init(context.applicationContext) }

        val settingsRepo = ServiceLocator.settingsRepository
        val (notificationsEnabled, prayerRemindersEnabled) = runCatching {
            runBlocking {
                val enabled = settingsRepo.notificationsEnabled.first()
                val reminders = settingsRepo.prayerRemindersEnabled.first()
                enabled to reminders
            }
        }.getOrDefault(true to true)

        if (!notificationsEnabled || !prayerRemindersEnabled) {
            Log.d(TAG, "Notifications or prayer reminders disabled, ignoring alarm broadcast")
            return
        }

        val prayerNameStr = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: return
        val prayerName = runCatching { PrayerName.valueOf(prayerNameStr) }.getOrNull()
        if (prayerName == null) {
            Log.e(TAG, "Unknown prayer name extra: $prayerNameStr")
            return
        }

        val adhanFlags = runCatching {
            runBlocking {
                val f = settingsRepo.fajrAdhanEnabled.first()
                val d = settingsRepo.dhuhrAdhanEnabled.first()
                val a = settingsRepo.asrAdhanEnabled.first()
                val m = settingsRepo.maghribAdhanEnabled.first()
                val i = settingsRepo.ishaAdhanEnabled.first()
                booleanArrayOf(f, d, a, m, i)
            }
        }.getOrDefault(booleanArrayOf(true, true, true, true, true))

        val isPrayerEnabled = when (prayerName) {
            PrayerName.FAJR -> adhanFlags[0]
            PrayerName.DHUHR -> adhanFlags[1]
            PrayerName.ASR -> adhanFlags[2]
            PrayerName.MAGHRIB -> adhanFlags[3]
            PrayerName.ISHA -> adhanFlags[4]
            else -> true
        }

        if (!isPrayerEnabled) {
            Log.d(TAG, "Adhan for $prayerName is disabled by user setting, skipping playback")
            return
        }

        val serviceIntent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_PLAY_ADHAN
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME, prayerName.name)
        }

        Log.d(TAG, "Starting AdhanPlaybackService for prayer: ${prayerName.name}")
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }.onFailure { e ->
            Log.e(TAG, "Failed to start AdhanPlaybackService", e)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PrayerAlarmScheduler.rescheduleAll(context)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to reschedule alarms after prayer alarm", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
