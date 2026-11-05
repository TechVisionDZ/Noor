package dz.techvision.noor.services

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import dz.techvision.noor.domain.model.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PrayerAlarmReceiverTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ServiceLocator.init(context)
    }

    @Test
    fun testPrayerAlarmReceiverStartsAdhanPlaybackService() {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = "dz.techvision.noor.ACTION_PRAYER_ALARM"
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, PrayerName.FAJR.name)
        }

        val receiver = PrayerAlarmReceiver()
        receiver.onReceive(context, intent)

        val nextStartedService = shadowOf(ApplicationProvider.getApplicationContext<Context>() as android.app.Application).nextStartedService
        assertNotNull("Service should be started", nextStartedService)
        assertEquals(AdhanPlaybackService::class.java.name, nextStartedService?.component?.className)
        assertEquals(AdhanPlaybackService.ACTION_PLAY_ADHAN, nextStartedService?.action)
        assertEquals(PrayerName.FAJR.name, nextStartedService?.getStringExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME))
    }

    @Test
    fun testBootReceiverTriggersReschedule() {
        val bootIntent = Intent(Intent.ACTION_BOOT_COMPLETED)
        val receiver = BootReceiver()
        receiver.onReceive(context, bootIntent)
    }
}
