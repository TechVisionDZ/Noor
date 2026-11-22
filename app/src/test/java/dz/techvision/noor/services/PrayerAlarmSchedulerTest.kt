package dz.techvision.noor.services

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dz.techvision.noor.domain.model.CalculationMethod
import dz.techvision.noor.domain.model.DailyPrayerSchedule
import dz.techvision.noor.domain.model.PrayerName
import dz.techvision.noor.domain.model.PrayerTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
class PrayerAlarmSchedulerTest {

    private lateinit var context: Context
    private lateinit var alarmManager: AlarmManager
    private lateinit var shadowAlarmManager: ShadowAlarmManager

    private val zone: ZoneId = ZoneId.of("UTC")
    private val prayerDate: LocalDate = LocalDate.now().plusDays(2)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ServiceLocator.init(context)
        alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        shadowAlarmManager = shadowOf(alarmManager)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @After
    fun tearDown() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @Test
    fun `all enabled prayers are scheduled at their exact trigger time`() {
        val schedule = schedule(prayerDate)

        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedules = listOf(schedule),
            notificationsEnabled = true,
            prayerRemindersEnabled = true,
            adhanEnabled = allEnabled(),
            nowProvider = { midnightBefore(prayerDate) },
        )

        val alarms = shadowAlarmManager.scheduledAlarms
        assertEquals(PrayerName.obligatoryPrayers.size, alarms.size)

        for (prayer in PrayerName.obligatoryPrayers) {
            val expectedCode = PrayerAlarmScheduler.generateRequestCode(prayerDate, prayer.ordinal)
            val alarm = alarms.firstOrNull { shadowOf(it.operation).requestCode == expectedCode }
            assertNotNull("Alarm for ${prayer.name} should be scheduled", alarm)
            val expectedTime = ZonedDateTime.of(prayerDate, timeOf(prayer), zone)
                .toInstant()
                .toEpochMilli()
            assertEquals(expectedTime, alarm!!.triggerAtTime)
            assertTrue("Exact alarms must be allowed to wake the device", alarm.allowWhileIdle)
        }
    }

    @Test
    fun `a disabled prayer is never scheduled`() {
        val schedule = schedule(prayerDate)
        val flags = allEnabled().toMutableMap().apply { put(PrayerName.FAJR, false) }

        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedules = listOf(schedule),
            notificationsEnabled = true,
            prayerRemindersEnabled = true,
            adhanEnabled = flags,
            nowProvider = { midnightBefore(prayerDate) },
        )

        val codes = shadowAlarmManager.scheduledAlarms.map { shadowOf(it.operation).requestCode }
        assertFalse(
            "Fajr is disabled and must not have an alarm",
            codes.contains(PrayerAlarmScheduler.generateRequestCode(prayerDate, PrayerName.FAJR.ordinal)),
        )
        assertEquals(PrayerName.obligatoryPrayers.size - 1, codes.size)
    }

    @Test
    fun `the master notification switch prevents scheduling`() {
        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedules = listOf(schedule(prayerDate)),
            notificationsEnabled = false,
            prayerRemindersEnabled = true,
            adhanEnabled = allEnabled(),
            nowProvider = { midnightBefore(prayerDate) },
        )

        assertEquals(0, shadowAlarmManager.scheduledAlarms.size)
    }

    @Test
    fun `the prayer reminders switch prevents scheduling`() {
        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedules = listOf(schedule(prayerDate)),
            notificationsEnabled = true,
            prayerRemindersEnabled = false,
            adhanEnabled = allEnabled(),
            nowProvider = { midnightBefore(prayerDate) },
        )

        assertEquals(0, shadowAlarmManager.scheduledAlarms.size)
    }

    @Test
    fun `already elapsed prayers are not scheduled again`() {
        // It is 18:00 local: Fajr, Dhuhr and Asr have passed, only Maghrib and
        // Isha remain for today.
        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedules = listOf(schedule(prayerDate)),
            notificationsEnabled = true,
            prayerRemindersEnabled = true,
            adhanEnabled = allEnabled(),
            nowProvider = { ZonedDateTime.of(prayerDate, LocalTime.of(18, 0), zone) },
        )

        val codes = shadowAlarmManager.scheduledAlarms.map { shadowOf(it.operation).requestCode }
        assertEquals(2, codes.size)
        assertTrue(codes.contains(PrayerAlarmScheduler.generateRequestCode(prayerDate, PrayerName.MAGHRIB.ordinal)))
        assertTrue(codes.contains(PrayerAlarmScheduler.generateRequestCode(prayerDate, PrayerName.ISHA.ordinal)))
    }

    /**
     * Regression for v1.1.9: on Android 14+ `SCHEDULE_EXACT_ALARM` is denied by
     * default, and the old fallback called `setAlarmClock()` — which needs the
     * very same permission and threw. Every prayer alarm disappeared. The
     * scheduler must degrade to an inexact alarm instead of dropping it.
     */
    @Test
    fun `without exact alarm permission alarms fall back to an inexact alarm`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedules = listOf(schedule(prayerDate)),
            notificationsEnabled = true,
            prayerRemindersEnabled = true,
            adhanEnabled = allEnabled(),
            nowProvider = { midnightBefore(prayerDate) },
        )

        val alarms = shadowAlarmManager.scheduledAlarms
        assertEquals(
            "Prayer alarms must still be registered without exact-alarm permission",
            PrayerName.obligatoryPrayers.size,
            alarms.size,
        )
        assertTrue(
            "Fallback must be a Doze-safe inexact alarm",
            alarms.all { it.allowWhileIdle },
        )
    }

    @Test
    fun `canScheduleExactAlarms reflects the system grant`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        assertTrue(PrayerAlarmScheduler.canScheduleExactAlarms(context))

        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        assertFalse(PrayerAlarmScheduler.canScheduleExactAlarms(context))
    }

    @Test
    fun `cancelAlarmsRemovesScheduledAlarms`() {
        val schedule = schedule(prayerDate)

        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedules = listOf(schedule),
            notificationsEnabled = true,
            prayerRemindersEnabled = true,
            adhanEnabled = allEnabled(),
            nowProvider = { midnightBefore(prayerDate) },
        )
        assertEquals(PrayerName.obligatoryPrayers.size, shadowAlarmManager.scheduledAlarms.size)

        PrayerAlarmScheduler.cancelAlarms(context, schedule)
        assertEquals("Alarms should be cancelled", 0, shadowAlarmManager.scheduledAlarms.size)
    }

    @Test
    fun `multi-day scheduling registers both days`() {
        val dayOne = prayerDate
        val dayTwo = prayerDate.plusDays(1)

        PrayerAlarmScheduler.scheduleAlarms(
            context = context,
            schedules = listOf(schedule(dayOne, fajrOnly = true), schedule(dayTwo, fajrOnly = true)),
            notificationsEnabled = true,
            prayerRemindersEnabled = true,
            adhanEnabled = allEnabled(),
            nowProvider = { midnightBefore(dayOne) },
        )

        assertEquals(2, shadowAlarmManager.scheduledAlarms.size)
        val codes = shadowAlarmManager.scheduledAlarms.map { shadowOf(it.operation).requestCode }
        assertTrue(codes.contains(PrayerAlarmScheduler.generateRequestCode(dayOne, PrayerName.FAJR.ordinal)))
        assertTrue(codes.contains(PrayerAlarmScheduler.generateRequestCode(dayTwo, PrayerName.FAJR.ordinal)))
    }

    @Test
    fun `request codes are unique across dates and prayers`() {
        val today = LocalDate.of(2025, 5, 10)
        val tomorrow = LocalDate.of(2025, 5, 11)

        val codes = mutableSetOf<Int>()
        for (date in listOf(today, tomorrow)) {
            for (prayer in PrayerName.obligatoryPrayers) {
                val code = PrayerAlarmScheduler.generateRequestCode(date, prayer.ordinal)
                assertTrue("Request code $code should be unique", codes.add(code))
            }
        }

        assertNotEquals(
            PrayerAlarmScheduler.generateRequestCode(today, PrayerName.DHUHR.ordinal),
            PrayerAlarmScheduler.generateRequestCode(tomorrow, PrayerName.FAJR.ordinal),
        )
    }

    private fun allEnabled(): Map<PrayerName, Boolean> =
        PrayerName.obligatoryPrayers.associateWith { true }

    private fun midnightBefore(date: LocalDate): ZonedDateTime =
        ZonedDateTime.of(date, LocalTime.MIDNIGHT, zone)

    private fun schedule(date: LocalDate, fajrOnly: Boolean = false): DailyPrayerSchedule =
        DailyPrayerSchedule(
            date = date,
            hijriReadable = "1 Muharram 1448",
            timezone = zone.id,
            method = CalculationMethod.MUSLIM_WORLD_LEAGUE,
            prayers = if (fajrOnly) {
                listOf(PrayerTime(PrayerName.FAJR, timeOf(PrayerName.FAJR)))
            } else {
                PrayerName.entries.map { PrayerTime(it, timeOf(it)) }
            },
        )

    private fun timeOf(prayer: PrayerName): LocalTime = when (prayer) {
        PrayerName.FAJR -> LocalTime.of(5, 0)
        PrayerName.SUNRISE -> LocalTime.of(6, 30)
        PrayerName.DHUHR -> LocalTime.of(12, 15)
        PrayerName.ASR -> LocalTime.of(15, 30)
        PrayerName.SUNSET -> LocalTime.of(18, 45)
        PrayerName.MAGHRIB -> LocalTime.of(19, 0)
        PrayerName.ISHA -> LocalTime.of(20, 30)
    }
}
