package dz.techvision.noor.services

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import androidx.test.core.app.ApplicationProvider
import dz.techvision.noor.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrayerAlarmManifestTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `application declares minimum SDK 36 for Android 16 platform mandate`() {
        assertEquals(36, context.applicationInfo.minSdkVersion)
    }

    @Test
    fun `all permissions required by the alarm pipeline are declared`() {
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val permissions = info.requestedPermissions?.toSet().orEmpty()

        assertTrue(permissions.contains(Manifest.permission.POST_NOTIFICATIONS))
        assertTrue(permissions.contains(Manifest.permission.RECEIVE_BOOT_COMPLETED))
        assertTrue(permissions.contains(Manifest.permission.SCHEDULE_EXACT_ALARM))
        assertTrue(
            "Android 14+ needs an install-granted exact-alarm permission",
            permissions.contains(Manifest.permission.USE_EXACT_ALARM),
        )
        assertTrue(permissions.contains(Manifest.permission.FOREGROUND_SERVICE))
        assertTrue(permissions.contains(Manifest.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK))
    }

    @Test
    fun `Adhan service is a non-exported media playback foreground service`() {
        val info = context.packageManager.getServiceInfo(
            ComponentName(context, AdhanPlaybackService::class.java),
            0,
        )

        assertFalse(info.exported)
        assertEquals(
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            info.foregroundServiceType,
        )
    }

    @Test
    fun `prayer alarm receiver is declared and not exported`() {
        val info = context.packageManager.getReceiverInfo(
            ComponentName(context, PrayerAlarmReceiver::class.java),
            0,
        )

        assertFalse(info.exported)
        assertTrue(info.enabled)
    }

    @Test
    fun `boot receiver resolves every event that invalidates alarms`() {
        val events = listOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            android.app.AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )

        for (action in events) {
            val resolved = context.packageManager.queryBroadcastReceivers(Intent(action), 0)
            assertTrue(
                "BootReceiver must receive $action",
                resolved.any { it.activityInfo.name == BootReceiver::class.java.name },
            )
        }
    }

    @Test
    fun `prayer and media channels are always created before posting`() {
        NotificationChannels.createChannels(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val prayer = manager.getNotificationChannel(NotificationChannels.CHANNEL_PRAYER)
        val media = manager.getNotificationChannel(NotificationChannels.CHANNEL_MEDIA)

        assertNotNull(prayer)
        assertNotNull(media)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, prayer.importance)
        assertEquals(NotificationManager.IMPORTANCE_LOW, media.importance)
        assertEquals(
            context.getString(R.string.notification_prayer_reminders),
            prayer.name.toString(),
        )
    }
}
