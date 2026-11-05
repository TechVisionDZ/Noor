package dz.techvision.noor

import android.app.Application
import dz.techvision.noor.services.NotificationChannels
import dz.techvision.noor.services.PrayerAlarmScheduler
import dz.techvision.noor.services.ServiceLocator
import dz.techvision.noor.utils.SettingsBootstrapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NoorApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Locales are persisted in DataStore and applied manually, so
        // AndroidX auto-storage is disabled via the manifest service entry.
        ServiceLocator.init(this)
        NotificationChannels.createChannels(this)
        // Apply the stored language and night mode before the first Activity is
        // created, otherwise a process restart would start on the system
        // locale/theme and visibly switch afterwards.
        SettingsBootstrapper.restorePersistedSettings()

        // Asynchronously restore scheduled prayer alarms on application startup
        CoroutineScope(Dispatchers.IO).launch {
            PrayerAlarmScheduler.rescheduleAll(this@NoorApplication)
        }
    }
}
