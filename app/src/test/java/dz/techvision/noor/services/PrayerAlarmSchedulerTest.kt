package dz.techvision.noor.services

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dz.techvision.noor.domain.model.CalculationMethod
import dz.techvision.noor.domain.model.DailyPrayerSchedule
import dz.techvision.noor.domain.model.PrayerName
import dz.techvision.noor.domain.model.PrayerTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PrayerAlarmSchedulerTest {

    private lateinit var context: Context
    private lateinit var alarmManager: AlarmManager
    private lateinit var shadowAlarmManager: ShadowAlarmManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ServiceLocator.init(context)
        alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        shadowAlarmManager = shadowOf(alarmManager)
    }

    @Test
    fun testGenerateRequestCodeUniquenessAcrossDatesAndPrayers() {
        val today = LocalDate.of(2025, 5, 10)
        val tomorrow = LocalDate.of(2025, 5, 11)

        val codes = mutableSetOf<Int>()
        for (date in listOf(today, tomorrow)) {
            for (prayer in PrayerName.obligatoryPrayers) {
                val code = PrayerAlarmScheduler.generateRequestCode(date, prayer.ordinal)
                assertTrue("Request code $code should be unique", codes.add(code))
            }
        }

        val todayDhuhrCode = PrayerAlarmScheduler.generateRequestCode(today, PrayerName.DHUHR.ordinal)
        val tomorrowFajrCode = PrayerAlarmScheduler.generateRequestCode(tomorrow, PrayerName.FAJR.ordinal)
        assertNotEquals("Today Dhuhr and Tomorrow Fajr request codes must not collide", todayDhuhrCode, tomorrowFajrCode)
    }

    @Test
    fun testScheduleAlarmsForFivePrayers() {
        val futureDate = LocalDate.now().plusDays(1)
        val schedule = DailyPrayerSchedule(
            date = futureDate,
            hijriReadable = "1 Muharram 1448",
            timezone = "UTC",
            method = CalculationMethod.MUSLIM_WORLD_LEAGUE,
            prayers = listOf(
                PrayerTime(PrayerName.FAJR, LocalTime.of(5, 0)),
                PrayerTime(PrayerName.SUNRISE, LocalTime.of(6, 30)),
                PrayerTime(PrayerName.DHUHR, LocalTime.of(12, 15)),
                PrayerTime(PrayerName.ASR, LocalTime.of(15, 30)),
                PrayerTime(PrayerName.SUNSET, LocalTime.of(18, 45)),
                PrayerTime(PrayerName.MAGHRIB, LocalTime.of(19, 0)),
                PrayerTime(PrayerName.ISHA, LocalTime.of(20, 30)),
            ),
        )

        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedule = schedule,
            notificationsEnabled = true,
            prayerRemindersEnabled = true,
        )

        val scheduledAlarms = shadowAlarmManager.scheduledAlarms
        assertTrue("At least 5 alarms scheduled", scheduledAlarms.size >= 5)

        for (prayer in PrayerName.obligatoryPrayers) {
            val expectedCode = PrayerAlarmScheduler.generateRequestCode(futureDate, prayer.ordinal)
            val alarm = scheduledAlarms.firstOrNull { shadowOf(it.operation).requestCode == expectedCode }
            assertNotNull("Alarm for ${prayer.name} should be scheduled", alarm)
        }
    }

    @Test
    fun testScheduleAlarmsWhenDisabledDoesNotSchedule() {
        val futureDate = LocalDate.now().plusDays(1)
        val schedule = DailyPrayerSchedule(
            date = futureDate,
            hijriReadable = "1 Muharram 1448",
            timezone = "UTC",
            method = CalculationMethod.MUSLIM_WORLD_LEAGUE,
            prayers = listOf(
                PrayerTime(PrayerName.FAJR, LocalTime.of(5, 0)),
                PrayerTime(PrayerName.DHUHR, LocalTime.of(12, 15)),
            ),
        )

        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedule = schedule,
            notificationsEnabled = false,
            prayerRemindersEnabled = true,
        )

        val scheduledAlarms = shadowAlarmManager.scheduledAlarms
        assertEquals("No alarms should be scheduled when notificationsEnabled=false", 0, scheduledAlarms.size)
    }

    @Test
    fun testCancelAlarmsRemovesScheduledAlarms() {
        val futureDate = LocalDate.now().plusDays(1)
        val schedule = DailyPrayerSchedule(
            date = futureDate,
            hijriReadable = "1 Muharram 1448",
            timezone = "UTC",
            method = CalculationMethod.MUSLIM_WORLD_LEAGUE,
            prayers = listOf(
                PrayerTime(PrayerName.FAJR, LocalTime.of(5, 0)),
                PrayerTime(PrayerName.DHUHR, LocalTime.of(12, 15)),
            ),
        )

        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedule = schedule,
            notificationsEnabled = true,
            prayerRemindersEnabled = true,
        )

        PrayerAlarmScheduler.cancelAlarms(context, schedule)
        val scheduledAlarms = shadowAlarmManager.scheduledAlarms
        assertEquals("Alarms should be cancelled", 0, scheduledAlarms.size)
    }

    @Test
    fun testMultiDayScheduling() {
        val today = LocalDate.now().plusDays(1)
        val tomorrow = today.plusDays(1)

        val scheduleToday = DailyPrayerSchedule(
            date = today,
            hijriReadable = "1 Muharram 1448",
            timezone = "UTC",
            method = CalculationMethod.MUSLIM_WORLD_LEAGUE,
            prayers = listOf(PrayerTime(PrayerName.FAJR, LocalTime.of(5, 0))),
        )
        val scheduleTomorrow = DailyPrayerSchedule(
            date = tomorrow,
            hijriReadable = "2 Muharram 1448",
            timezone = "UTC",
            method = CalculationMethod.MUSLIM_WORLD_LEAGUE,
            prayers = listOf(PrayerTime(PrayerName.FAJR, LocalTime.of(5, 0))),
        )

        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedules = listOf(scheduleToday, scheduleTomorrow),
            notificationsEnabled = true,
            prayerRemindersEnabled = true,
        )

        val scheduledAlarms = shadowAlarmManager.scheduledAlarms
        assertEquals("Alarms for both days should be scheduled", 2, scheduledAlarms.size)
    }
}
