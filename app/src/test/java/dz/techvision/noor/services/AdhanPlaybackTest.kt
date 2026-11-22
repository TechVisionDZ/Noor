package dz.techvision.noor.services

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.PrayerName
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class AdhanPlaybackTest {

    private lateinit var application: Application
    private lateinit var context: Context

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        context = application
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        // Let the real MediaPlayer path (raw resource → prepare → start) run
        // instead of failing on Robolectric's missing media metadata.
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(180_000, 0) }
        AdhanPlaybackService.upcomingAlarmRescheduler = null
    }

    @After
    fun tearDown() {
        AdhanPlaybackService.stopActivePlayback()
        AdhanPlaybackService.upcomingAlarmRescheduler = { ctx ->
            PrayerAlarmScheduler.rescheduleAll(ctx)
        }
        ShadowMediaPlayer.resetStaticState()
    }

    @Test
    fun `play action shows the prayer foreground notification and starts playback`() {
        val intent = playIntent(PrayerName.FAJR)
        val controller = Robolectric.buildService(AdhanPlaybackService::class.java, intent).create()
        val service = controller.get()

        // Robolectric's ServiceController.startCommand() returns the controller
        // rather than onStartCommand()'s result, so invoke the lifecycle method
        // directly to assert the contract the platform relies on.
        val result = service.onStartCommand(intent, 0, 1)

        assertEquals(Service.START_NOT_STICKY, result)
        val shadowService = shadowOf(service)
        assertEquals(PrayerNotifications.PLAYBACK_NOTIFICATION_ID, shadowService.lastForegroundNotificationId)
        assertTrue(shadowService.isLastForegroundNotificationAttached)

        val notification = shadowService.lastForegroundNotification
        assertEquals(
            context.getString(R.string.notification_prayer_time_title),
            notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
        )
        assertEquals(NotificationChannels.CHANNEL_PRAYER, notification.channelId)
        assertTrue("MediaPlayer should be playing the Adhan", AdhanPlaybackService.isPlaybackActive)

        controller.destroy()
    }

    @Test
    fun `the visible reminder is replaced by the playback notification without duplicates`() {
        assertTrue(PrayerNotifications.showPrayerTime(context, PrayerName.MAGHRIB))
        val notificationManager = shadowOf(
            application.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager,
        )
        assertTrue(
            notificationManager.getNotification(PrayerNotifications.reminderNotificationId(PrayerName.MAGHRIB)) != null,
        )

        val controller = Robolectric.buildService(
            AdhanPlaybackService::class.java,
            playIntent(PrayerName.MAGHRIB),
        ).create()
        controller.startCommand(0, 1)

        assertTrue(
            "The separate reminder must be folded into the ongoing notification",
            notificationManager.getNotification(PrayerNotifications.reminderNotificationId(PrayerName.MAGHRIB)) == null,
        )
        assertTrue(notificationManager.getNotification(PrayerNotifications.PLAYBACK_NOTIFICATION_ID) != null)

        controller.destroy()
    }

    @Test
    fun `stop action removes the notification and stops the service`() {
        val controller = Robolectric.buildService(
            AdhanPlaybackService::class.java,
            playIntent(PrayerName.DHUHR),
        ).create()
        controller.startCommand(0, 1)
        assertTrue(AdhanPlaybackService.isPlaybackActive)

        val stopIntent = Intent(context, AdhanPlaybackService::class.java)
            .setAction(AdhanPlaybackService.ACTION_STOP_ADHAN)
        val result = controller.get().onStartCommand(stopIntent, 0, 2)

        assertEquals(Service.START_NOT_STICKY, result)
        assertFalse(AdhanPlaybackService.isPlaybackActive)
        assertTrue(shadowOf(controller.get()).isStoppedBySelf)

        controller.destroy()
    }

    @Test
    fun `an unsupported action never starts audio or a foreground notification`() {
        val intent = Intent(context, AdhanPlaybackService::class.java)
            .setAction("unexpected")
        val controller = Robolectric.buildService(AdhanPlaybackService::class.java, intent).create()

        controller.startCommand(0, 1)

        assertFalse(AdhanPlaybackService.isPlaybackActive)
        assertTrue(shadowOf(controller.get()).isStoppedBySelf)

        controller.destroy()
    }

    @Test
    fun `stopActivePlaybackSafe`() {
        AdhanPlaybackService.stopActivePlayback()
        assertFalse(AdhanPlaybackService.isPlaybackActive)
    }

    private fun playIntent(prayer: PrayerName): Intent =
        Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_PLAY_ADHAN
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME, prayer.name)
        }
}
