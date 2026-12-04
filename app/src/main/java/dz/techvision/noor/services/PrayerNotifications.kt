package dz.techvision.noor.services

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dz.techvision.noor.MainActivity
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.PrayerName
import dz.techvision.noor.presentation.common.labelRes

/**
 * Single source of truth for the user-visible prayer notification.
 *
 * The notification is posted by [PrayerAlarmReceiver] as soon as the alarm
 * fires, independently from [AdhanPlaybackService]. That way a prayer time is
 * never silent just because a foreground-service start was rejected by the OS:
 * the reminder is already on screen even if audio cannot start.
 */
object PrayerNotifications {

    /** Ongoing notification owned by the playback foreground service. */
    const val PLAYBACK_NOTIFICATION_ID = 2000

    /** One removable reminder notification per prayer of the day. */
    fun reminderNotificationId(prayerName: PrayerName): Int = 1000 + prayerName.ordinal

    fun canPostNotifications(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Posts the prayer-time reminder. Returns false when the OS does not allow
     * notifications; callers must still attempt audio playback in that case.
     */
    fun showPrayerTime(context: Context, prayerName: PrayerName): Boolean {
        if (!canPostNotifications(context)) return false
        // Checked inline as well as in canPostNotifications: the notification
        // call must be guarded within the same scope, and a revocation between
        // the two checks would otherwise throw.
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return runCatching {
            NotificationChannels.createChannels(context)
            NotificationManagerCompat.from(context).notify(
                reminderNotificationId(prayerName),
                buildPrayerTime(context, prayerName),
            )
            true
        }.getOrDefault(false)
    }

    fun cancelPrayerTime(context: Context, prayerName: PrayerName) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(reminderNotificationId(prayerName))
        }
    }

    fun buildPrayerTime(context: Context, prayerName: PrayerName): Notification {
        val prayerLabel = context.getString(prayerName.labelRes)
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            reminderNotificationId(prayerName),
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(context, NotificationChannels.CHANNEL_PRAYER)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.notification_prayer_time_title))
            .setContentText(context.getString(R.string.notification_prayer_time_text, prayerLabel))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .build()
    }
}
