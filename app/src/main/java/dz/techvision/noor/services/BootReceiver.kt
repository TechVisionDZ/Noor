package dz.techvision.noor.services

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Restores prayer alarms after events that invalidate AlarmManager state:
 * reboot, time/timezone changes and app replacement. The exact-alarm
 * permission grant is included because alarms can only be re-registered as
 * exact once the user allows them.
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootReceiver"
    }

    /** Replaceable in tests; production always restores the real alarms. */
    internal var reschedule: suspend (Context) -> Unit = { context ->
        PrayerAlarmScheduler.rescheduleAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d(TAG, "onReceive triggered with action: $action")
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        ) {
            NotificationChannels.createChannels(context)

            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    reschedule(context.applicationContext)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to reschedule prayer alarms on system event", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
