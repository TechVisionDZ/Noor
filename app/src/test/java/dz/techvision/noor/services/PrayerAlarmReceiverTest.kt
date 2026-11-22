package dz.techvision.noor.services

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class PrayerAlarmReceiverTest {

    private lateinit var application: Application
    private lateinit var context: Context
    private lateinit var notificationManager: NotificationManager

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        context = application
        notificationManager = application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @Test
    fun `enabled prayer posts a reminder and starts the Adhan service`() {
        val receiver = receiverWith(enabledFajr())

        receiver.onReceive(context, alarmIntent(PrayerName.FAJR))

        val notification = shadowOf(notificationManager)
            .getNotification(PrayerNotifications.reminderNotificationId(PrayerName.FAJR))
        assertNotNull("Prayer reminder notification should be visible", notification)
        assertEquals(
            context.getString(R.string.notification_prayer_time_title),
            notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
        )
        assertEquals(
            context.getString(R.string.notification_prayer_time_text, context.getString(R.string.prayer_fajr)),
            notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
        )
        assertEquals(NotificationChannels.CHANNEL_PRAYER, notification.channelId)

        val started = shadowOf(application).nextStartedService
        assertNotNull("Adhan service should be started", started)
        assertEquals(AdhanPlaybackService::class.java.name, started?.component?.className)
        assertEquals(AdhanPlaybackService.ACTION_PLAY_ADHAN, started?.action)
        assertEquals(PrayerName.FAJR.name, started?.getStringExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME))
    }

    @Test
    fun `a disabled prayer produces neither a reminder nor audio`() {
        val receiver = receiverWith(
            enabledFajr().copy(adhanEnabled = mapOf(PrayerName.FAJR to false)),
        )

        receiver.onReceive(context, alarmIntent(PrayerName.FAJR))

        assertNull(
            shadowOf(notificationManager)
                .getNotification(PrayerNotifications.reminderNotificationId(PrayerName.FAJR)),
        )
        assertNull("Disabled prayer must not start the Adhan service", shadowOf(application).nextStartedService)
    }

    @Test
    fun `master notifications off suppresses the whole alarm`() {
        val receiver = receiverWith(enabledFajr().copy(notificationsEnabled = false))

        receiver.onReceive(context, alarmIntent(PrayerName.FAJR))

        assertNull(
            shadowOf(notificationManager)
                .getNotification(PrayerNotifications.reminderNotificationId(PrayerName.FAJR)),
        )
        assertNull(shadowOf(application).nextStartedService)
    }

    @Test
    fun `prayer reminders off suppresses the whole alarm`() {
        val receiver = receiverWith(enabledFajr().copy(prayerRemindersEnabled = false))

        receiver.onReceive(context, alarmIntent(PrayerName.FAJR))

        assertNull(
            shadowOf(notificationManager)
                .getNotification(PrayerNotifications.reminderNotificationId(PrayerName.FAJR)),
        )
        assertNull(shadowOf(application).nextStartedService)
    }

    @Test
    fun `audio still starts when notification permission is denied`() {
        shadowOf(application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val receiver = receiverWith(enabledFajr())

        receiver.onReceive(context, alarmIntent(PrayerName.FAJR))

        assertNull(
            "Notification must not be posted without POST_NOTIFICATIONS",
            shadowOf(notificationManager)
                .getNotification(PrayerNotifications.reminderNotificationId(PrayerName.FAJR)),
        )
        val started = shadowOf(application).nextStartedService
        assertNotNull("Adhan audio must not depend on notification permission", started)
        assertEquals(AdhanPlaybackService.ACTION_PLAY_ADHAN, started?.action)
    }

    @Test
    fun `unknown prayer and unrelated actions are ignored`() {
        val receiver = receiverWith(enabledFajr())

        receiver.onReceive(context, alarmIntent(null))
        receiver.onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))

        assertNull(shadowOf(application).nextStartedService)
        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun `boot receiver handles restore events without throwing`() {
        val latch = CountDownLatch(3)
        val receiver = BootReceiver().apply { reschedule = { latch.countDown() } }

        receiver.onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        receiver.onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        receiver.onReceive(context, Intent(android.app.AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED))

        assertTrue("All system events should trigger a reschedule", latch.await(5, TimeUnit.SECONDS))
    }

    private fun enabledFajr(): PrayerReminderPreferences = PrayerReminderPreferences(
        notificationsEnabled = true,
        prayerRemindersEnabled = true,
        adhanEnabled = PrayerName.obligatoryPrayers.associateWith { true },
    )

    private fun receiverWith(preferences: PrayerReminderPreferences): PrayerAlarmReceiver =
        PrayerAlarmReceiver().apply { preferencesLoader = { preferences } }

    private fun alarmIntent(prayerName: PrayerName?): Intent =
        Intent(PrayerAlarmReceiver.ACTION_PRAYER_ALARM).apply {
            prayerName?.let { putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, it.name) }
        }
}
