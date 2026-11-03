package dz.techvision.noor.services

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dz.techvision.noor.domain.model.PrayerName
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "dz.techvision.noor.ACTION_PRAYER_ALARM") return

        val settingsRepo = ServiceLocator.settingsRepository
        val (notificationsEnabled, prayerRemindersEnabled) = runBlocking {
            val enabled = settingsRepo.notificationsEnabled.first()
            val reminders = settingsRepo.prayerRemindersEnabled.first()
            enabled to reminders
        }

        if (!notificationsEnabled || !prayerRemindersEnabled) return

        val prayerNameStr = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: return
        val prayerName = runCatching { PrayerName.valueOf(prayerNameStr) }.getOrNull() ?: return

        val adhanFlags = runBlocking {
            val f = settingsRepo.fajrAdhanEnabled.first()
            val d = settingsRepo.dhuhrAdhanEnabled.first()
            val a = settingsRepo.asrAdhanEnabled.first()
            val m = settingsRepo.maghribAdhanEnabled.first()
            val i = settingsRepo.ishaAdhanEnabled.first()
            booleanArrayOf(f, d, a, m, i)
        }

        val isPrayerEnabled = when (prayerName) {
            PrayerName.FAJR -> adhanFlags[0]
            PrayerName.DHUHR -> adhanFlags[1]
            PrayerName.ASR -> adhanFlags[2]
            PrayerName.MAGHRIB -> adhanFlags[3]
            PrayerName.ISHA -> adhanFlags[4]
            else -> true
        }

        if (!isPrayerEnabled) return

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val serviceIntent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_PLAY_ADHAN
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME, prayerName.name)
        }
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }
    }
}
