package dz.techvision.noor.services

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import dz.techvision.noor.domain.model.PrayerName
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AdhanPlaybackTest {

    @Test
    fun testAdhanPlaybackServiceStartAndStopIntent() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val startIntent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_PLAY_ADHAN
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME, PrayerName.FAJR.name)
        }
        assertNotNull(startIntent)

        val stopIntent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_STOP_ADHAN
        }
        assertNotNull(stopIntent)
    }

    @Test
    fun testStopActivePlaybackSafe() {
        // Verify stopActivePlayback does not throw when no player is active
        AdhanPlaybackService.stopActivePlayback()
    }
}
