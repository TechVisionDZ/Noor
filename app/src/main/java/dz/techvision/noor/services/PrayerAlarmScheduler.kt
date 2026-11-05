package dz.techvision.noor.services

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import dz.techvision.noor.MainActivity
import dz.techvision.noor.domain.model.DailyPrayerSchedule
import dz.techvision.noor.domain.model.GeographicPoint
import dz.techvision.noor.domain.model.LocationMode
import dz.techvision.noor.domain.model.PrayerName
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

object PrayerAlarmScheduler {
    private const val TAG = "PrayerAlarmScheduler"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"

    fun scheduleAlarms(
        context: Context,
        schedule: DailyPrayerSchedule,
        notificationsEnabled: Boolean,
        prayerRemindersEnabled: Boolean,
    ) {
        scheduleAlarms(context, listOf(schedule), notificationsEnabled, prayerRemindersEnabled)
    }

    fun scheduleAlarms(
        context: Context,
        schedules: List<DailyPrayerSchedule>,
        notificationsEnabled: Boolean,
        prayerRemindersEnabled: Boolean,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        for (schedule in schedules) {
            cancelAlarms(context, schedule)
        }

        if (!notificationsEnabled || !prayerRemindersEnabled) return

        val settingsRepo = ServiceLocator.settingsRepository
        val adhanFlags = runCatching {
            runBlocking {
                val f = settingsRepo.fajrAdhanEnabled.first()
                val d = settingsRepo.dhuhrAdhanEnabled.first()
                val a = settingsRepo.asrAdhanEnabled.first()
                val m = settingsRepo.maghribAdhanEnabled.first()
                val i = settingsRepo.ishaAdhanEnabled.first()
                booleanArrayOf(f, d, a, m, i)
            }
        }.getOrDefault(booleanArrayOf(true, true, true, true, true))

        for (schedule in schedules) {
            val zoneId = runCatching { ZoneId.of(schedule.timezone) }.getOrDefault(ZoneId.systemDefault())
            val now = ZonedDateTime.now(zoneId)

            for (prayerTime in schedule.prayers) {
                if (!prayerTime.prayer.isObligatoryPrayer) continue

                val isPrayerEnabled = when (prayerTime.prayer) {
                    PrayerName.FAJR -> adhanFlags[0]
                    PrayerName.DHUHR -> adhanFlags[1]
                    PrayerName.ASR -> adhanFlags[2]
                    PrayerName.MAGHRIB -> adhanFlags[3]
                    PrayerName.ISHA -> adhanFlags[4]
                    else -> true
                }

                if (!isPrayerEnabled) continue

                val prayerDateTime = ZonedDateTime.of(schedule.date, prayerTime.time, zoneId)
                if (prayerDateTime.isAfter(now)) {
                    val triggerAtMillis = prayerDateTime.toInstant().toEpochMilli()
                    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                        action = "dz.techvision.noor.ACTION_PRAYER_ALARM"
                        putExtra(EXTRA_PRAYER_NAME, prayerTime.prayer.name)
                    }
                    val requestCode = generateRequestCode(schedule.date, prayerTime.prayer.ordinal)
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )

                    scheduleAlarmItem(
                        context = context,
                        alarmManager = alarmManager,
                        triggerAtMillis = triggerAtMillis,
                        pendingIntent = pendingIntent,
                        requestCode = requestCode,
                        prayerName = prayerTime.prayer.name,
                    )
                }
            }
        }
    }

    private fun scheduleAlarmItem(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        requestCode: Int,
        prayerName: String,
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                    Log.d(TAG, "Scheduled setExactAndAllowWhileIdle for $prayerName at $triggerAtMillis (code=$requestCode)")
                } else {
                    val showIntent = PendingIntent.getActivity(
                        context,
                        requestCode,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                    alarmManager.setAlarmClock(clockInfo, pendingIntent)
                    Log.d(TAG, "Scheduled setAlarmClock for $prayerName at $triggerAtMillis (code=$requestCode)")
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                Log.d(TAG, "Scheduled setExactAndAllowWhileIdle for $prayerName at $triggerAtMillis (code=$requestCode)")
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                Log.d(TAG, "Scheduled setExact for $prayerName at $triggerAtMillis (code=$requestCode)")
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm permission missing, falling back to setAlarmClock for $prayerName", se)
            runCatching {
                val showIntent = PendingIntent.getActivity(
                    context,
                    requestCode,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(clockInfo, pendingIntent)
            }.onFailure { e ->
                Log.e(TAG, "Fallback setAlarmClock failed for $prayerName", e)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule alarm for $prayerName", e)
        }
    }

    suspend fun rescheduleAll(context: Context) {
        runCatching {
            ServiceLocator.init(context)
            val settingsRepo = ServiceLocator.settingsRepository
            val notificationsEnabled = settingsRepo.notificationsEnabled.first()
            val prayerRemindersEnabled = settingsRepo.prayerRemindersEnabled.first()

            val today = LocalDate.now()
            val tomorrow = today.plusDays(1)

            if (!notificationsEnabled || !prayerRemindersEnabled) {
                cancelAlarmsForDateRange(context, listOf(today, tomorrow))
                return
            }

            val locationMode = settingsRepo.prayerLocationMode.first()
            val manualLat = settingsRepo.prayerManualLatitude.first()
            val manualLon = settingsRepo.prayerManualLongitude.first()
            val method = settingsRepo.prayerCalculationMethod.first()
            val school = settingsRepo.prayerAsrSchool.first().apiId

            val point = if (locationMode == LocationMode.MANUAL && manualLat != null && manualLon != null) {
                GeographicPoint(manualLat, manualLon)
            } else {
                ServiceLocator.locationRepository.obtainLocation().getOrNull() ?: GeographicPoint(0.0, 0.0)
            }

            val prayerRepo = ServiceLocator.prayerRepository
            val todaySchedule = prayerRepo.getCached(today, point, method, school)
            val tomorrowSchedule = prayerRepo.getCached(tomorrow, point, method, school)

            val schedulesToSchedule = listOfNotNull(todaySchedule, tomorrowSchedule)
            if (schedulesToSchedule.isNotEmpty()) {
                scheduleAlarms(context, schedulesToSchedule, notificationsEnabled, prayerRemindersEnabled)
            }
        }.onFailure { e ->
            Log.e(TAG, "Error during rescheduleAll", e)
        }
    }

    fun cancelAlarms(context: Context, schedule: DailyPrayerSchedule) {
        cancelAlarmsForDateRange(context, listOf(schedule.date))
    }

    fun cancelAlarmsForDateRange(context: Context, dates: List<LocalDate>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (date in dates) {
            for (prayerName in PrayerName.obligatoryPrayers) {
                val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    action = "dz.techvision.noor.ACTION_PRAYER_ALARM"
                    putExtra(EXTRA_PRAYER_NAME, prayerName.name)
                }
                val requestCode = generateRequestCode(date, prayerName.ordinal)
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                alarmManager.cancel(pendingIntent)
            }
        }
    }

    internal fun generateRequestCode(date: LocalDate, prayerOrdinal: Int): Int {
        val epochDayPart = (date.toEpochDay() % 100000).toInt()
        return epochDayPart * 10 + prayerOrdinal
    }
}
